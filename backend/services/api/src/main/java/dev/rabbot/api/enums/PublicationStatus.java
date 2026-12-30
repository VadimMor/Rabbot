package dev.rabbot.api.enums;

// Статус публикации. Совпадает с CHECK в таблице publication (V7).
// api создаёт публикации только в SCHEDULED, остальные статусы ставят scheduler и publisher.
public enum PublicationStatus {
    SCHEDULED,   // ждёт своего времени
    DISPATCHED,  // scheduler отправил PublishDue в Kafka
    PUBLISHING,  // publisher начал попытку
    RETRY_WAIT,  // попытка не удалась, ждём next_attempt_at
    PUBLISHED,   // вышла в соцсети
    FAILED,      // окончательно не вышла
    CANCELLED    // отменена пользователем
}