package dev.rabbot.api.utils;

// Запрос правильный по формату, но бессмысленный (например, один канал указан дважды) → HTTP 400.
// Отличие от ConflictException (409): там запрос нормальный, но не подходит текущее состояние данных.
public class BadRequestException extends RuntimeException {

    public BadRequestException(String message) {
        super(message);
    }
}