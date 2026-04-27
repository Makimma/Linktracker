# Scrapper

Сервис `scrapper` хранит чаты, ссылки, подписки и теги, периодически проверяет ссылки на обновления и отправляет уведомления в `bot`.

## Что реализовано

- REST API для чатов и подписок:
  - `POST /tg-chat/{id}`
  - `DELETE /tg-chat/{id}`
  - `GET /links`
  - `POST /links`
  - `DELETE /links`
- PostgreSQL как основное хранилище данных
- SQL-миграции через Liquibase
- 2 способа работы с БД:
  - `sql` через `NamedParameterJdbcTemplate`
  - `orm` через Spring Data JPA / Hibernate
- переключение реализации через `app.database.access-type`
- HTTP-клиенты GitHub и StackOverflow
- scheduler для проверки ссылок
- REST-клиент и gRPC-клиент для отправки обновлений в `bot`
- отправка уведомлений в `bot` через Kafka
- Transactional Outbox для отправки уведомлений
- gRPC-сервер для операций `bot -> scrapper`
- unit, integration и e2e тесты

## Порты

- HTTP: `8081`
- gRPC: `9091`

## Конфигурация

Основные настройки лежат в `src/main/resources/application.yaml`.

Переменные для PostgreSQL задаются через корневой `.env`.

Для локального запуска должны быть заданы:

- `POSTGRES_USER`
- `POSTGRES_PASSWORD`

Токены внешних API хранятся в `API-tokens.env`.

Минимально для запуска `scrapper` должны быть доступны:

```powershell
$env:GITHUB_TOKEN="<github-token>"
$env:STACKOVERFLOW_KEY="<optional-stackoverflow-key>"
$env:STACKOVERFLOW_ACCESS_KEY="<optional-stackoverflow-access-token>"
```

Основные параметры:

- `spring.datasource.*` - подключение к PostgreSQL
- `app.database.access-type` - способ доступа к БД: `sql` или `orm`
- `spring.kafka.bootstrap-servers` - адрес Kafka
- `spring.kafka.properties.schema.registry.url` - адрес Schema Registry
- `app.kafka.update-topic` - топик исходящих обновлений
- `app.notifications.transport` - транспорт уведомлений: `kafka` или `http`
- `app.outbox.enabled` - включает Transactional Outbox
- `app.bot.url` - REST URL `bot`
- `app.bot-grpc.host` / `app.bot-grpc.port` - gRPC адрес `bot`
- `app.scheduler.delay` - период проверки ссылок
- `app.github.*` - настройки GitHub API
- `app.stackoverflow.*` - настройки StackOverflow API
- `app.scheduler.delay` - интервал между запусками проверки ссылок
- `app.scheduler.link-batch-size` - размер батча ссылок для обработки
- `app.scheduler.chat-batch-size` - размер батча чатов для обработки
- `app.scheduler.github-issues-page-size` - размер страницы при запросе обновлений из GitHub API
- `app.scheduler.stackoverflow-page-size` - размер страницы при запросе обновлений из StackOverflow API
- `app.scheduler.preview-limit` - максимальная длина превью текста обновления
- `app.scheduler.thread-count` - количество потоков для параллельной обработки ссылок внутри одного батча

## Миграции

Liquibase migrations лежат в корневом каталоге `migrations`.

При локальном запуске через Compose миграции выполняются отдельным шагом сервисом `liquibase-migrations`.

## Локальный запуск

Сначала нужно поднять БД и применить миграции:

```powershell
docker compose up -d db
docker compose run --rm liquibase-migrations
```

Для работы Kafka-транспорта нужно поднять Kafka и Schema Registry:

```powershell
docker compose up -d kafka-1 kafka-2 kafka-3 kafka-init schema-registry
```

После этого можно запускать `scrapper` из IDE или через Maven:

```powershell
.\mvnw.cmd -pl scrapper -am spring-boot:run
```

## Проверка

Запуск тестов модуля:

```powershell
.\mvnw.cmd -pl scrapper -am test
```

Проверка интеграции `Scrapper -> Kafka -> Bot`:

```powershell
.\mvnw.cmd -pl e2e-tests -am -Dtest=KafkaNotificationsE2ETest test
```

Проверка статического анализа:

```powershell
.\mvnw.cmd -pl scrapper -am clean compile spotless:check modernizer:modernizer spotbugs:check pmd:check pmd:cpd-check
```

## Transport

Поддерживаются оба варианта взаимодействия с `bot`: REST и gRPC.

Транспорт выбирается через property `app.bot-client.transport`.

Поддерживаемые значения:

- `rest`
- `grpc`

