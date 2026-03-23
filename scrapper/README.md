# Scrapper

Сервис `scrapper` хранит чаты и подписки, периодически проверяет ссылки и отправляет уведомления в `bot`.

## Что реализовано

- REST API для чатов и подписок:
  - `POST /tg-chat/{id}`
  - `DELETE /tg-chat/{id}`
  - `GET /links`
  - `POST /links`
  - `DELETE /links`
- in-memory репозитории для чатов, ссылок и подписок
- HTTP-клиенты GitHub и StackOverflow
- Scheduler
- REST клиент для отправки обновлений в `bot`
- gRPC сервер для операций `bot -> scrapper`
- gRPC клиент для отправки обновлений `scrapper -> bot`
- unit, integration и e2e тесты

## Порты

- HTTP: `8081`
- gRPC: `9091`

## Конфигурация

Основные настройки лежат в [application.yaml](/C:/Users/wifid/IdeaProjects/link-tracker/scrapper/src/main/resources/application.yaml).

Переменные окружения:

```powershell
$env:GITHUB_TOKEN="<github-token>"
$env:STACKOVERFLOW_KEY="<optional-stackoverflow-key>"
$env:STACKOVERFLOW_ACCESS_KEY="<optional-stackoverflow-access-token>"
```

Основные параметры:
- `app.bot.url` — REST URL `bot`
- `app.bot-grpc.host` / `app.bot-grpc.port` — gRPC адрес `bot`
- `app.scheduler.delay` — период проверки ссылок
- `app.github.*` — настройки GitHub API
- `app.stackoverflow.*` — настройки StackOverflow API

## Запуск

```powershell
.\mvnw.cmd -pl scrapper -am spring-boot:run
```

## Проверка

Запуск тестов модуля:

```powershell
.\mvnw.cmd -pl scrapper -am test
```

Проверка статического анализа:

```powershell
.\mvnw.cmd -pl scrapper -am clean compile spotless:check modernizer:modernizer spotbugs:check pmd:check pmd:cpd-check
```

## Примечание по transport

Поддерживаются оба варианта взаимодействия: REST и gRPC.
Транспорт для клиента `bot` в модуле `scrapper` выбирается через property `app.bot-client.transport`.
Поддерживаемые значения:
- `rest`
- `grpc`
