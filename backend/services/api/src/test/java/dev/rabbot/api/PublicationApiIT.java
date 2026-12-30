package dev.rabbot.api;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Планирование публикаций: POST /posts/{id}/schedule и GET /posts/{id}/publications.
class PublicationApiIT extends AbstractIntegrationTest {

    private UUID tenantA;
    private UUID tenantB;
    private String brandOfA;
    private UUID telegramOfA;

    // Время в будущем, обрезанное до секунд: значение из БД потом сравнивается
    // с ним без расхождений в микросекундах.
    private final Instant tomorrow = Instant.now().plus(1, ChronoUnit.DAYS).truncatedTo(ChronoUnit.SECONDS);

    @BeforeEach
    void setUp() throws Exception {
        tenantA = createTenant("tenant-a");
        tenantB = createTenant("tenant-b");
        brandOfA = createBrand(tenantA, """
                {"name": "Rabbot Coffee"}""");
        telegramOfA = insertChannel(tenantA, brandOfA, "TELEGRAM", "-100111");
    }

    // ---------- помощники ----------

    // Канал создаём прямо в БД: API подключения каналов (OAuth) ещё нет. Статус по умолчанию — CONNECTED.
    private UUID insertChannel(UUID tenantId, String brandId, String platform, String externalId) {
        UUID id = UUID.randomUUID();
        jdbc.update("""
                INSERT INTO core.channel
                    (id, tenant_id, brand_id, platform, external_account_id, display_name, scopes)
                VALUES (?, ?, ?::uuid, ?, ?, ?, ARRAY['post'])
                """, id, tenantId, brandId, platform, externalId, "Test " + platform);
        return id;
    }

    // Черновик с одним выбранным вариантом для Telegram (version = 0).
    private String createDraftPost() throws Exception {
        MvcResult result = mvc.perform(post("/api/v1/brands/{brandId}/posts", brandOfA)
                        .header(TENANT_HEADER, tenantA)
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {"title": "Пост", "kind": "TEXT",
                                 "variants": [{"platform": "TELEGRAM", "body": "Текст для Telegram"}]}"""))
                .andExpect(status().isCreated())
                .andReturn();
        return JsonPath.read(body(result), "$.id");
    }

    // Одобренный пост: черновик → submit (version 1) → approve (version 2).
    private String createApprovedPost() throws Exception {
        String id = createDraftPost();
        mvc.perform(post("/api/v1/posts/{id}/submit", id)
                        .param("version", "0")
                        .header(TENANT_HEADER, tenantA))
                .andExpect(status().isOk());
        mvc.perform(post("/api/v1/posts/{id}/approve", id)
                        .param("version", "1")
                        .header(TENANT_HEADER, tenantA)
                        .contentType(APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk());
        return id;
    }

    // POST /posts/{id}/schedule от имени tenantA. items — JSON-массив для поля publications.
    private ResultActions schedule(String postId, int version, String items) throws Exception {
        return mvc.perform(post("/api/v1/posts/{id}/schedule", postId)
                .param("version", String.valueOf(version))
                .header(TENANT_HEADER, tenantA)
                .contentType(APPLICATION_JSON)
                .content("{\"publications\": " + items + "}"));
    }

    // Один элемент запроса. Instant.toString() — ISO-8601 в UTC ("…Z"), такой формат Jackson понимает.
    private static String item(UUID channelId, Instant at) {
        return "{\"channelId\": \"" + channelId + "\", \"scheduledAt\": \"" + at + "\"}";
    }

    private int publicationsInDb() {
        return jdbc.queryForObject("SELECT count(*) FROM core.publication", Integer.class);
    }

    private String postStatusInDb(String postId) {
        return jdbc.queryForObject("SELECT status FROM core.post WHERE id = ?::uuid", String.class, postId);
    }

    // ---------- основной путь ----------

    @Test
    void schedulesApprovedPost() throws Exception {
        String postId = createApprovedPost();

        schedule(postId, 2, "[" + item(telegramOfA, tomorrow) + "]")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SCHEDULED"))
                .andExpect(jsonPath("$.version").value(3));

        mvc.perform(get("/api/v1/posts/{id}/publications", postId).header(TENANT_HEADER, tenantA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].channelId").value(telegramOfA.toString()))
                .andExpect(jsonPath("$[0].platform").value("TELEGRAM"))
                .andExpect(jsonPath("$[0].status").value("SCHEDULED"))
                .andExpect(jsonPath("$[0].attempts").value(0));

        // Время сохранилось точно, в UTC.
        OffsetDateTime saved = jdbc.queryForObject(
                "SELECT scheduled_at FROM core.publication", OffsetDateTime.class);
        assertThat(saved.toInstant()).isEqualTo(tomorrow);
    }

    // ---------- статус поста и версия ----------

    @Test
    void draftCannotBeScheduled() throws Exception {
        String postId = createDraftPost();

        schedule(postId, 0, "[" + item(telegramOfA, tomorrow) + "]")
                .andExpect(status().isConflict());

        assertThat(publicationsInDb()).isZero();
    }

    @Test
    void staleVersionIsConflict() throws Exception {
        String postId = createApprovedPost();

        schedule(postId, 1, "[" + item(telegramOfA, tomorrow) + "]")
                .andExpect(status().isConflict());

        assertThat(publicationsInDb()).isZero();
    }

    // ---------- неверный запрос (400) ----------

    @Test
    void timeInPastIsRejected() throws Exception {
        String postId = createApprovedPost();
        Instant hourAgo = Instant.now().minus(1, ChronoUnit.HOURS);

        schedule(postId, 2, "[" + item(telegramOfA, hourAgo) + "]")
                .andExpect(status().isBadRequest());

        assertThat(publicationsInDb()).isZero();
    }

    @Test
    void sameChannelTwiceIsRejected() throws Exception {
        String postId = createApprovedPost();

        schedule(postId, 2, "[" + item(telegramOfA, tomorrow) + ","
                + item(telegramOfA, tomorrow.plus(1, ChronoUnit.HOURS)) + "]")
                .andExpect(status().isBadRequest());

        assertThat(publicationsInDb()).isZero();
    }

    @Test
    void emptyListIsRejected() throws Exception {
        String postId = createApprovedPost();

        schedule(postId, 2, "[]")
                .andExpect(status().isBadRequest());
    }

    // ---------- каналы ----------

    @Test
    void channelOfAnotherTenantIsNotFound() throws Exception {
        String brandOfB = createBrand(tenantB, """
                {"name": "Чужой бренд"}""");
        UUID telegramOfB = insertChannel(tenantB, brandOfB, "TELEGRAM", "-100222");
        String postId = createApprovedPost();

        schedule(postId, 2, "[" + item(telegramOfB, tomorrow) + "]")
                .andExpect(status().isNotFound());
    }

    @Test
    void channelOfAnotherBrandIsConflict() throws Exception {
        String otherBrand = createBrand(tenantA, """
                {"name": "Другой бренд"}""");
        UUID otherTelegram = insertChannel(tenantA, otherBrand, "TELEGRAM", "-100333");
        String postId = createApprovedPost();

        schedule(postId, 2, "[" + item(otherTelegram, tomorrow) + "]")
                .andExpect(status().isConflict());
    }

    @Test
    void disconnectedChannelIsConflict() throws Exception {
        jdbc.update("UPDATE core.channel SET status = 'DISCONNECTED' WHERE id = ?", telegramOfA);
        String postId = createApprovedPost();

        schedule(postId, 2, "[" + item(telegramOfA, tomorrow) + "]")
                .andExpect(status().isConflict());
    }

    // ---------- атомарность ----------

    // Telegram подходит, а для VK у поста нет варианта. Ответ 409, и не должно сохраниться
    // ничего — даже публикация в Telegram, которую сервис успел создать первой.
    @Test
    void nothingIsSavedIfOneChannelFails() throws Exception {
        UUID vkOfA = insertChannel(tenantA, brandOfA, "VK", "-200111");
        String postId = createApprovedPost();

        schedule(postId, 2, "[" + item(telegramOfA, tomorrow) + "," + item(vkOfA, tomorrow) + "]")
                .andExpect(status().isConflict());

        assertThat(publicationsInDb()).isZero();
        assertThat(postStatusInDb(postId)).isEqualTo("APPROVED");
    }

    // ---------- изоляция ----------

    @Test
    void publicationsOfAnotherTenantAreNotVisible() throws Exception {
        String postId = createApprovedPost();
        schedule(postId, 2, "[" + item(telegramOfA, tomorrow) + "]")
                .andExpect(status().isOk());

        mvc.perform(get("/api/v1/posts/{id}/publications", postId).header(TENANT_HEADER, tenantB))
                .andExpect(status().isNotFound());
    }
}