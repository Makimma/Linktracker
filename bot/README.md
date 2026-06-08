# Bot

Сервис `bot` отвечает за взаимодействие с пользователем через Telegram и принимает обработанные уведомления от `ai-agent`.

## Что реализовано

- команды `/start`, `/help`, `/track`, `/untrack`, `/list`
- диалоговый сценарий для `/track`
- отмена диалога через `/cancel`
- регистрация Telegram-чата в `scrapper`
- получение обновлений по REST: `POST /updates`
- получение обработанных обновлений через Kafka
- gRPC сервер для приема обновлений от `scrapper`
- REST и gRPC клиенты для вызова `scrapper`
- retry, DLQ и идемпотентная обработка уведомлений
- timeout, retry и circuit breaker для REST-вызовов в `scrapper`
- rate limiting входящих HTTP-запросов по IP
- unit, contract, blackbox и e2e тесты

## Порты

- HTTP: `8080`
- gRPC: `9090`

## Конфигурация

Основные настройки лежат в [application.yaml](/C:/Users/wifid/IdeaProjects/link-tracker/bot/src/main/resources/application.yaml).

Обязательная переменная окружения:

```powershell
$env:APP_TELEGRAM_TOKEN="<telegram-bot-token>"
```

Основные параметры:
- `app.telegram.token` — токен Telegram-бота
- `app.telegram.polling-enabled` — включает polling Telegram API
- `spring.kafka.bootstrap-servers` — адрес Kafka
- `spring.kafka.properties.schema.registry.url` — адрес Schema Registry
- `app.kafka.update-topic` — топик входящих обработанных обновлений, по умолчанию `link.processed-updates`
- `app.kafka.max-attempts` — количество попыток обработки сообщения
- `app.scrapper.url` — REST URL `scrapper`
- `app.scrapper.connect-timeout` / `app.scrapper.read-timeout` — timeout для REST-вызовов в `scrapper`
- `app.scrapper-grpc.host` / `app.scrapper-grpc.port` — gRPC адрес `scrapper`
- `app.http-retry.*` — настройки retry для исходящих REST-вызовов
- `app.circuit-breaker.*` — настройки circuit breaker для исходящих REST-вызовов
- `app.rate-limiting.*` — настройки ограничения входящих HTTP-запросов по IP

## Reliability

Rate limiting включается через:

```yaml
app:
  rate-limiting:
    enabled: true
    capacity: 100
    refill-tokens: 100
    refill-period: 1m
```

При превышении лимита `bot` возвращает `429 Too Many Requests`.

## Запуск

```powershell
.\mvnw.cmd -pl bot -am spring-boot:run
```

Если нужен запуск без Telegram polling, например для e2e:

```powershell
$env:APP_TELEGRAM_POLLING_ENABLED="false"
.\mvnw.cmd -pl bot -am spring-boot:run
```

## Проверка

Запуск тестов модуля:

```powershell
.\mvnw.cmd -pl bot -am test
```

Проверка Kafka-интеграции:

```powershell
.\mvnw.cmd -pl e2e-tests -am -Dtest=KafkaNotificationsE2ETest test
```

Контрактный HTTP endpoint:
- `POST /updates`

Ручная проверка gRPC endpoint:

```powershell
.\tools\grpcurl\grpcurl.exe -plaintext localhost:9090 list
```

## Примечание по transport

Поддерживаются оба варианта взаимодействия: REST и gRPC.
Транспорт для клиента `scrapper` в модуле `bot` выбирается через property `app.scrapper-client.transport`.
Поддерживаемые значения:
- `rest`
- `grpc`
