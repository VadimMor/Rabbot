package dev.rabbot.publisher;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

// Контейнеры для тестов publisher. Пока только PostgreSQL, Kafka добавим в шаге 2c.
// Копия класса из api: тестовый код модули друг другу не отдают,
// а общий тестовый модуль ради одного бина пока не нужен.
@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfiguration {

    // @ServiceConnection: Spring Boot возьмёт из контейнера URL, логин и пароль
    // и подставит их вместо datasource из application.yml.
    @Bean
    @ServiceConnection
    PostgreSQLContainer postgres() {
        // Та же версия, что в docker compose.
        return new PostgreSQLContainer(DockerImageName.parse("postgres:17-alpine"));
    }
}