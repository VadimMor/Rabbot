package dev.rabbot.publisher;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

// Точка входа сервиса publisher: получает команды "пора публиковать" (publish.due)
// и публикует посты в соцсети. Сканирует пакет dev.rabbot.publisher и ниже.
@SpringBootApplication
public class PublisherApplication {

    public static void main(String[] args) {
        SpringApplication.run(PublisherApplication.class, args);
    }
}