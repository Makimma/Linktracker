# LinkTracker

Многомодульный проект для отслеживания обновлений по ссылкам.

Сервисы:
- `bot` — telegram-бот
- `scrapper` — хранение подписок, проверка ссылок и отправка уведомлений
- `ai-agent` — фильтрация и суммаризация Kafka-обновлений
- `avro-contract` — общий Avro-контракт для Kafka
- `grpc-contract` — общий protobuf-контракт для gRPC
- `e2e-tests` — blackbox и Testcontainers тесты

## Документация по модулям

- [bot/README.md](./bot/README.md)
- [scrapper/README.md](./scrapper/README.md)
- [ai-agent/README.md](./ai-agent/README.md)

## Полезные ссылки

- Общая техническая справка: [HELP.md](./HELP.md)

