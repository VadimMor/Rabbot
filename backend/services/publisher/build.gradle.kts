plugins {
    java
    // Spring Boot: задачи bootRun, bootJar и управление версиями библиотек.
    id("org.springframework.boot") version "4.0.0"
}

group = "dev.rabbot"
version = "0.1.0-SNAPSHOT"

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

repositories {
    mavenCentral()
}

dependencies {
    // BOM Spring Boot: версии всех starter-ов ниже берутся из него.
    implementation(platform(org.springframework.boot.gradle.plugin.SpringBootPlugin.BOM_COORDINATES))

    // HTTP-сервер нужен только для /actuator/health (проверки Kubernetes). REST API у сервиса нет.
    implementation("org.springframework.boot:spring-boot-starter-webmvc")
    // /actuator/health; с JDBC в нём сам появляется индикатор "db".
    implementation("org.springframework.boot:spring-boot-starter-actuator")
    // JdbcClient и транзакции. Без JPA: запросов мало, они точечные, и SQL должен быть виден явно.
    implementation("org.springframework.boot:spring-boot-starter-jdbc")

    // JDBC-драйвер PostgreSQL нужен только во время работы.
    runtimeOnly("org.postgresql:postgresql")

    // ---------- тесты ----------
    // JUnit 5, AssertJ, Mockito, JsonPath.
    testImplementation("org.springframework.boot:spring-boot-starter-test")
    // MockMvc: запрос к /actuator/health без настоящего сетевого порта.
    testImplementation("org.springframework.boot:spring-boot-starter-webmvc-test")
    // Spring Boot + Testcontainers (@ServiceConnection).
    testImplementation("org.springframework.boot:spring-boot-testcontainers")
    testImplementation("org.testcontainers:testcontainers-junit-jupiter")
    testImplementation("org.testcontainers:testcontainers-postgresql")
    // Flyway только в тестах: накатить те же миграции из db/migration на чистую базу.
    // В бою схему меняет отдельный контейнер flyway, как и для api.
    testImplementation("org.springframework.boot:spring-boot-starter-flyway")
    testImplementation("org.flywaydb:flyway-database-postgresql")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.test {
    useJUnitPlatform()
    // Печатать в консоль каждый тест и полный текст ошибок.
    testLogging {
        events("passed", "skipped", "failed")
        exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
    }
}