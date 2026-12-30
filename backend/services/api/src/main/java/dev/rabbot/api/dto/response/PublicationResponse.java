package dev.rabbot.api.dto.response;

import dev.rabbot.api.enums.PublicationStatus;
import dev.rabbot.api.enums.SocialPlatform;

import java.time.Instant;
import java.util.UUID;

// Публикация для клиента. platform дублирует площадку канала,
// чтобы интерфейсу не нужен был отдельный запрос канала ради иконки.
public record PublicationResponse(
        UUID id,
        UUID postVariantId,
        UUID channelId,
        SocialPlatform platform,
        Instant scheduledAt,
        PublicationStatus status,
        int attempts,
        String externalPostId,
        String externalUrl,
        String lastError,
        Instant publishedAt,
        Instant createdAt
) {
}