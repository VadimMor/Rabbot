package dev.rabbot.api.controller;

import dev.rabbot.api.dto.request.ScheduleRequest;
import dev.rabbot.api.dto.response.PostResponse;
import dev.rabbot.api.dto.response.PublicationResponse;
import dev.rabbot.api.services.PublicationService;
import dev.rabbot.api.utils.CurrentTenant;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

// Публикации поста. Тот же базовый путь, что у ревью (/posts/{postId}),
// но отдельный контроллер: это другая часть жизненного цикла.
@RestController
@RequestMapping("/api/v1/posts/{postId}")
@Tag(name = "Публикации", description = "Расписание публикаций поста в каналы")
public class PublicationController {

    private final PublicationService publicationService;

    public PublicationController(PublicationService publicationService) {
        this.publicationService = publicationService;
    }

    @PostMapping("/schedule")
    @Operation(summary = "Запланировать",
            description = "Только одобренный пост. В каждый канал уйдёт выбранный вариант его площадки. "
                    + "Все каналы сохраняются вместе или ни один")
    public PostResponse schedule(@CurrentTenant UUID tenantId,
                                 @PathVariable UUID postId,
                                 @RequestParam int version,
                                 @Valid @RequestBody ScheduleRequest request) {
        return publicationService.schedule(tenantId, postId, version, request);
    }

    @GetMapping("/publications")
    @Operation(summary = "Публикации поста", description = "По времени публикации")
    public List<PublicationResponse> list(@CurrentTenant UUID tenantId, @PathVariable UUID postId) {
        return publicationService.listByPost(tenantId, postId);
    }
}