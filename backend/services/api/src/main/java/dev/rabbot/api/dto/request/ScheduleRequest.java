package dev.rabbot.api.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

// Тело POST /posts/{id}/schedule: в какие каналы и когда публиковать.
public record ScheduleRequest(
        // @Valid на элементе списка — чтобы проверились и поля внутри Item.
        // max = 20: защита от случайно огромного запроса; каналов у бренда единицы.
        @NotEmpty
        @Size(max = 20)
        List<@Valid @NotNull Item> publications
) {

    // Один канал — одно время.
    public record Item(
            @NotNull
            UUID channelId,

            // Instant: клиент присылает время с поясом ("…Z" или "+03:00"), в БД хранится UTC.
            // @Future: планировать в прошлое бессмысленно — scheduler сразу счёл бы публикацию просроченной.
            @NotNull
            @Future
            Instant scheduledAt
    ) {
    }
}