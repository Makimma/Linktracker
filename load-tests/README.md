# Нагрузочное тестирование Scrapper

Набор проверяет влияние кэширования на `GET /links` в трех режимах:

- без кэша;
- с Valkey cache;
- с Valkey cache и Client Side Cache.

Фактический API проекта использует `GET /links`, `POST /links`, `DELETE /links` и заголовок `Tg-Chat-Id`.

## Требования

- Docker Compose с запущенными `db`, `liquibase-migrations`, Valkey и остальной инфраструктурой проекта.
- Запущенный `scrapper` на `http://localhost:8081`.
- Установленный `k6`.

## Подготовка данных

По умолчанию создается `1000` чатов и `100` ссылок на каждый чат, всего `100000` ссылок.

```powershell
.\load-tests\scripts\seed-data.ps1
```

Параметры можно переопределить:

```powershell
.\load-tests\scripts\seed-data.ps1 -ChatIdStart 900000000 -ChatsCount 1000 -LinksPerChat 100
```

Скрипт идемпотентный: повторный запуск не должен создавать дубликаты.

## Настройки scrapper

Для всех режимов на время теста рекомендуется отключить scheduler:

```powershell
$env:SCHEDULER_ENABLED="false"
```

Без кэша:

```powershell
$env:LINKS_CACHE_ENABLED="false"
$env:LINKS_CACHE_CLIENT_SIDE_ENABLED="false"
```

Valkey cache:

```powershell
$env:LINKS_CACHE_ENABLED="true"
$env:LINKS_CACHE_CLIENT_SIDE_ENABLED="false"
```

Valkey cache + Client Side Cache:

```powershell
$env:LINKS_CACHE_ENABLED="true"
$env:LINKS_CACHE_CLIENT_SIDE_ENABLED="true"
```

После смены переменных окружения `scrapper` нужно перезапустить.

## Запуск

Короткий прогрев:

```powershell
.\load-tests\scripts\run-load-test.ps1 -Mode valkey -Vus 4 -RampUp 10s -Duration 30s
```

Полноценные прогоны:

```powershell
.\load-tests\scripts\run-load-test.ps1 -Mode no-cache
.\load-tests\scripts\run-load-test.ps1 -Mode valkey
.\load-tests\scripts\run-load-test.ps1 -Mode client-side
```

По умолчанию используется:

- `VUs = 2 * CPU cores`;
- `RampUp = 1m`;
- `Duration = 5m`;
- `READS_PER_MUTATION = 100`.

Результаты сохраняются в `load-tests/results`.

## Сценарий

Основная операция - `GET /links`.

Каждая сотая итерация VU выполняет mutation:

1. `POST /links` с временной ссылкой.
2. `DELETE /links` той же ссылки.

Так проверяется инвалидация кэша.

## Метрики

k6 собирает стандартные HTTP-метрики и дополнительные метрики:

- `get_links_duration`;
- `post_links_duration`;
- `delete_links_duration`;
- `get_links_200`;
- `post_links_200`;
- `delete_links_200`;
- `status_4xx`;
- `status_500`;
- `status_502_504`;
- `request_errors`.

