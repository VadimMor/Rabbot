// Плагин сам скачает JDK 25, если его нет на машине (через toolchain).
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

// Имя всего проекта.
rootProject.name = "rabbot"

// Подключаем сервис api. Имя модуля ":api", а лежит он в services/api.
// Каждый новый сервис добавляется сюда двумя такими строками.
include(":api")
project(":api").projectDir = file("services/api")

// ---------- библиотеки ----------
// Контракты событий Kafka: общие для всех сервисов.
include(":events")
project(":events").projectDir = file("libs/events")

// Transactional outbox: запись событий в БД в той же транзакции, что и данные.
include(":outbox")
project(":outbox").projectDir = file("libs/outbox")

// Публикация в соцсети: читает publish.due из Kafka и вызывает API площадок.
include(":publisher")
project(":publisher").projectDir = file("services/publisher")