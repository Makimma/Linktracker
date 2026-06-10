# AI Agent

Сервис читает сырые обновления из `link.raw-updates`, фильтрует их, суммаризирует длинные описания через YandexGPT Lite, определяет приоритет и группирует обновления по Telegram-чату. Результат публикуется в `link.processed-updates`.

## YandexGPT

Для доступа к API нужны:

- сервисный аккаунт с ролью `ai.languageModels.user`;
- API-ключ с областью действия `yc.ai.languageModels.execute`;
- идентификатор каталога Yandex Cloud.

```env
YANDEX_API_KEY=<API-ключ сервисного аккаунта>
YANDEX_FOLDER_ID=<идентификатор каталога>
```

Основные настройки находятся в `src/main/resources/application.yaml`:

- `ai-agent.prioritization.high-keywords` - ключевые слова высокого приоритета;
- `ai-agent.prioritization.low-keywords` - ключевые слова низкого приоритета;
- `ai-agent.grouping.window-ms` - окно группировки обновлений одного Telegram-чата;
- `ai-agent.summarization.threshold` - минимальная длина текста для вызова YandexGPT;
- `ai-agent.summarization.model` - используемая модель;
- `ai-agent.summarization.temperature` - вариативность ответа;
- `ai-agent.summarization.max-tokens` - максимальное количество токенов в ответе;
- `ai-agent.summarization.connect-timeout` - таймаут подключения;
- `ai-agent.summarization.read-timeout` - таймаут ответа;
- `ai-agent.summarization.prompt-resource` - системный промпт для суммаризации.

Текущая модель - `yandexgpt-lite`, API - `https://ai.api.cloud.yandex.net`.

## Запуск

```powershell
docker compose up -d kafka-1 kafka-2 kafka-3 kafka-init schema-registry
.\mvnw.cmd -pl ai-agent -am spring-boot:run
```

## Тесты

```powershell
.\mvnw.cmd -pl ai-agent -am test
```

## Docker

```powershell
.\mvnw.cmd -pl ai-agent -am package -DskipTests
docker build -t localhost/link-tracker-ai-agent:latest ai-agent
```

