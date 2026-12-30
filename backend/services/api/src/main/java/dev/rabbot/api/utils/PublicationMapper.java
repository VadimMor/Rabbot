package dev.rabbot.api.utils;

import dev.rabbot.api.dto.response.PublicationResponse;
import dev.rabbot.api.model.Publication;
import org.springframework.stereotype.Component;

// Сущность → DTO. Вызывать внутри транзакции: канал и вариант — LAZY-связи.
@Component
public class PublicationMapper {

    public PublicationResponse toResponse(Publication p) {
        return new PublicationResponse(
                p.getId(),
                // getId() у LAZY-связи запроса в БД не делает: id уже известен из колонки post_variant_id.
                p.getVariant().getId(),
                p.getChannel().getId(),
                p.getChannel().getPlatform(),
                p.getScheduledAt(),
                p.getStatus(),
                p.getAttempts(),
                p.getExternalPostId(),
                p.getExternalUrl(),
                p.getLastError(),
                p.getPublishedAt(),
                p.getCreatedAt());
    }
}