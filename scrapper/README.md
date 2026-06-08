# Scrapper

Сервис `scrapper` хранит чаты, ссылки, подписки и теги, периодически проверяет ссылки на обновления и отправляет сырые уведомления для `ai-agent`.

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
- отправка сырых уведомлений в `ai-agent` через Kafka
- fallback отправки уведомлений: HTTP -> Kafka
- timeout, retry и circuit breaker для внешних REST-вызовов
- Transactional Outbox для отправки уведомлений
- кэширование ответа `GET /links` в Valkey Cluster
- gRPC-сервер для операций `bot -> scrapper`
- unit, integration и e2e тесты

## Порты

- HTTP: `8081`
- gRPC: `9091`
- Valkey Cluster:
  - node 1: `6379`, cluster bus `16379`
  - node 2: `6380`, cluster bus `16380`
  - node 3: `6381`, cluster bus `16381`
  - node 4: `6382`, cluster bus `16382`
  - node 5: `6383`, cluster bus `16383`
  - node 6: `6384`, cluster bus `16384`

## Конфигурация

Основные настройки лежат в `src/main/resources/application.yaml`.

Переменные для PostgreSQL и Valkey задаются через корневой `.env`.

Для локального запуска должны быть заданы:

- `POSTGRES_USER`
- `POSTGRES_PASSWORD`
- `VALKEY_PASSWORD`
- `VALKEY_NODE_1`
- `VALKEY_NODE_2`
- `VALKEY_NODE_3`
- `LINKS_CACHE_ENABLED`
- `LINKS_CACHE_TTL`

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
- `app.kafka.update-topic` - топик исходящих сырых обновлений, по умолчанию `link.raw-updates`
- `app.notifications.transport` - транспорт уведомлений: `http`, `kafka` или `fallback`
- `app.outbox.enabled` - включает Transactional Outbox
- `spring.data.redis.password` - пароль подключения к Valkey
- `spring.data.redis.cluster.nodes` - список нод Valkey Cluster
- `spring.data.redis.timeout` - timeout подключения к Valkey
- `app.links-cache.enabled` - включает кэширование ответа `GET /links`
- `app.links-cache.ttl` - TTL записей кэша ссылок, например `5m`
- `app.bot.url` - REST URL `bot`
- `app.bot.connect-timeout` / `app.bot.read-timeout` - timeout для REST-вызовов в `bot`
- `app.bot-grpc.host` / `app.bot-grpc.port` - gRPC адрес `bot`
- `app.scheduler.delay` - период проверки ссылок
- `app.github.*` - настройки GitHub API
- `app.stackoverflow.*` - настройки StackOverflow API
- `app.http-retry.*` - настройки retry для исходящих REST-вызовов
- `app.circuit-breaker.*` - настройки circuit breaker для исходящих REST-вызовов
- `app.scheduler.delay` - интервал между запусками проверки ссылок
- `app.scheduler.link-batch-size` - размер батча ссылок для обработки
- `app.scheduler.chat-batch-size` - размер батча чатов для обработки
- `app.scheduler.github-issues-page-size` - размер страницы при запросе обновлений из GitHub API
- `app.scheduler.stackoverflow-page-size` - размер страницы при запросе обновлений из StackOverflow API
- `app.scheduler.preview-limit` - максимальная длина превью текста обновления
- `app.scheduler.thread-count` - количество потоков для параллельной обработки ссылок внутри одного батча

## Reliability

Retryable HTTP-статусы задаются в `app.http-retry.retryable-statuses`.

Для каждого внешнего сервиса создается отдельный resilience instance:

- `github`
- `stackoverflow`
- `bot`

По умолчанию уведомления отправляются в Kafka для последующей обработки `ai-agent`:

```yaml
app:
  notifications:
    transport: kafka
```

В режиме `fallback` `scrapper` сначала отправляет уведомление в `bot` по HTTP. Если HTTP-транспорт недоступен или вернул ошибку, уведомление отправляется через Kafka.

## Миграции

Liquibase migrations лежат в корневом каталоге `migrations`.

При локальном запуске через Compose миграции выполняются отдельным шагом сервисом `liquibase-migrations`.

## Valkey Cache

`scrapper` кэширует ответ `GET /links` в Valkey. Ключом является значение HTTP-заголовка `Tg-Chat-Id`, значением - JSON ответа `ListLinksResponse`.

Кэш инвалидируется при изменении списка ссылок:

- `POST /links` удаляет кэш текущего чата
- `DELETE /links` удаляет кэш текущего чата
- `DELETE /tg-chat/{id}` удаляет кэш удаляемого чата

Кэш можно отключить через конфигурацию:

```yaml
app:
  links-cache:
    enabled: false
```

Локальная compose-топология Valkey состоит из трех master-нод и трех replica-нод:

- `valkey-node-1` - master
- `valkey-node-2` - master
- `valkey-node-3` - master
- `valkey-node-4` - replica
- `valkey-node-5` - replica
- `valkey-node-6` - replica

В `spring.data.redis.cluster.nodes` достаточно указать seed-ноды. Остальные ноды кластера, включая replicas, клиент получает из topology Valkey Cluster.

```yaml
spring:
  data:
    redis:
      password: ${VALKEY_PASSWORD:valkey}
      cluster:
        nodes:
          - ${VALKEY_NODE_1:localhost:6379}
          - ${VALKEY_NODE_2:localhost:6380}
          - ${VALKEY_NODE_3:localhost:6381}

app:
  links-cache:
    enabled: ${LINKS_CACHE_ENABLED:true}
    ttl: ${LINKS_CACHE_TTL:5m}
```

## Локальный запуск

Сначала нужно поднять БД и применить миграции:

```powershell
docker compose up -d db
docker compose run --rm liquibase-migrations
```

Для работы кэша нужно поднять Valkey Cluster:

```powershell
docker compose up -d valkey-node-1 valkey-node-2 valkey-node-3 valkey-node-4 valkey-node-5 valkey-node-6 valkey-init
```

Проверить состояние кластера можно так:

```powershell
docker compose exec valkey-node-1 valkey-cli -a valkey cluster info
```

В рабочем состоянии команда должна вернуть `cluster_state:ok` и `cluster_slots_assigned:16384`.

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

Проверка Kafka-интеграции:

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

