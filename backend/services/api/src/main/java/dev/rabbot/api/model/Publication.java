package dev.rabbot.api.model;

import dev.rabbot.api.enums.PublicationStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.Generated;
import org.hibernate.generator.EventType;

import java.time.Instant;
import java.util.UUID;

// Публикация: какой вариант поста, в какой канал и когда (таблица core.publication, V7).
// api её только создаёт и читает. Дальше статус и результат меняют scheduler и publisher.
@Entity
@Table(name = "publication")
public class Publication {

    // В БД первичный ключ составной, (id, scheduled_at): у партиционированной таблицы
    // ключ партиции обязан входить в PK. В JPA помечаем @Id только id — UUID и так уникален,
    // а составной ключ усложнил бы каждый репозиторий и запрос.
    // Цена: UPDATE ... WHERE id = ? просматривает все партиции, а не одну. В api публикации
    // меняются редко, это допустимо. Горячий путь (scheduler) будет писать на чистом SQL.
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "tenant_id", nullable = false, updatable = false)
    private UUID tenantId;

    // Связи только в одну сторону и LAZY: в Post и Channel списков публикаций нет,
    // и при чтении публикации вариант и канал грузятся, только если к ним обратиться.
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "post_variant_id", nullable = false, updatable = false)
    private PostVariant variant;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "channel_id", nullable = false, updatable = false)
    private Channel channel;

    // Часть первичного ключа и ключ партиции. updatable = false: смена времени
    // перенесла бы строку в другую партицию и поменяла PK. Перенос времени сделаем
    // как «отменить старую публикацию и создать новую».
    @Column(name = "scheduled_at", nullable = false, updatable = false)
    private Instant scheduledAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private PublicationStatus status;

    // Поля ниже заполняют scheduler и publisher. В api они только для чтения:
    // insertable/updatable = false, чтобы Hibernate случайно не перезаписал их своими значениями.

    // DEFAULT 0 в БД. @Generated — перечитать значение после INSERT, чтобы в ответе был 0, а не пусто.
    @Generated(event = EventType.INSERT)
    @Column(name = "attempts", insertable = false, updatable = false)
    private int attempts;

    @Column(name = "next_attempt_at", insertable = false, updatable = false)
    private Instant nextAttemptAt;

    @Column(name = "external_post_id", insertable = false, updatable = false)
    private String externalPostId;

    @Column(name = "external_url", insertable = false, updatable = false)
    private String externalUrl;

    @Column(name = "last_error", insertable = false, updatable = false)
    private String lastError;

    @Column(name = "published_at", insertable = false, updatable = false)
    private Instant publishedAt;

    @Generated(event = EventType.INSERT)
    @Column(name = "created_at", insertable = false, updatable = false)
    private Instant createdAt;

    // Обновляется триггером publication_set_updated_at.
    @Generated(event = {EventType.INSERT, EventType.UPDATE})
    @Column(name = "updated_at", insertable = false, updatable = false)
    private Instant updatedAt;

    protected Publication() {
    }

    // Новая публикация всегда в SCHEDULED. tenantId берём из варианта:
    // составной FK (tenant_id, post_variant_id) не даст записать чужой.
    public Publication(PostVariant variant, Channel channel, Instant scheduledAt) {
        this.tenantId = variant.getTenantId();
        this.variant = variant;
        this.channel = channel;
        this.scheduledAt = scheduledAt;
        this.status = PublicationStatus.SCHEDULED;
    }

    public UUID getId() { return id; }
    public UUID getTenantId() { return tenantId; }
    public PostVariant getVariant() { return variant; }
    public Channel getChannel() { return channel; }
    public Instant getScheduledAt() { return scheduledAt; }
    public PublicationStatus getStatus() { return status; }
    public int getAttempts() { return attempts; }
    public Instant getNextAttemptAt() { return nextAttemptAt; }
    public String getExternalPostId() { return externalPostId; }
    public String getExternalUrl() { return externalUrl; }
    public String getLastError() { return lastError; }
    public Instant getPublishedAt() { return publishedAt; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}