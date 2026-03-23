# Bot

Сервис `bot` отвечает за взаимодействие с пользователем через Telegram и принимает уведомления от `scrapper`.

## Что реализовано

- команды `/start`, `/help`, `/track`, `/untrack`, `/list`
- диалоговый сценарий для `/track`
- отмена диалога через `/cancel`
- регистрация Telegram-чата в `scrapper`
- получение обновлений по REST: `POST /updates`
- gRPC сервер для приема обновлений от `scrapper`
- REST и gRPC клиенты для вызова `scrapper`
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
- `app.scrapper.url` — REST URL `scrapper`
- `app.scrapper-grpc.host` / `app.scrapper-grpc.port` — gRPC адрес `scrapper`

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
