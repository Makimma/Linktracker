# AI Agent

Сервис `ai-agent` читает сырые обновления из Kafka, фильтрует их, при необходимости сокращает описание и публикует обработанные обновления для `bot`.

## Что реализовано

- Kafka consumer для `link.raw-updates`
- фильтрация по стоп-словам
- фильтрация по исключенным авторам
- фильтрация по минимальной длине текста
- суммаризация-заглушка для длинных описаний
- публикация обработанных сообщений в `link.processed-updates`
- retry и DLT для некорректных Kafka-сообщений
- unit и Kafka integration тесты

## Порт

- HTTP: `8082`

## Конфигурация

Основные настройки лежат в `src/main/resources/application.yaml`.

Основные параметры:

- `spring.kafka.bootstrap-servers` - адрес Kafka
- `spring.kafka.properties.schema.registry.url` - адрес Schema Registry
- `app.kafka.raw-topic` - входной топик сырых обновлений
- `app.kafka.processed-topic` - выходной топик обработанных обновлений
- `app.kafka.max-attempts` - количество попыток обработки сообщения
- `ai-agent.filtering.stop-words` - стоп-слова
- `ai-agent.filtering.excluded-authors` - исключенные авторы
- `ai-agent.filtering.min-length` - минимальная длина описания
- `ai-agent.summarization.threshold` - порог суммаризации

Поле `author` во входном Kafka-контракте обязательно.

## Запуск

Для Kafka-транспорта нужны Kafka и Schema Registry:

```powershell
docker compose up -d kafka-1 kafka-2 kafka-3 kafka-init schema-registry
```

Запуск сервиса:

```powershell
.\mvnw.cmd -pl ai-agent -am spring-boot:run
```

## Проверка

```powershell
.\mvnw.cmd -pl ai-agent -am test
```

## Docker

```powershell
.\mvnw.cmd -pl ai-agent -am package -DskipTests
docker build -t localhost/link-tracker-ai-agent:latest ai-agent
```

