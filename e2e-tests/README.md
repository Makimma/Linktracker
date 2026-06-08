# E2E Tests

Модуль `e2e-tests` запускает blackbox-тесты через Testcontainers.

## Перед локальным запуском

Тесты ожидают, что локально уже существуют Docker-образы:
- `localhost/link-tracker-bot:latest`
- `localhost/link-tracker-scrapper:latest`
- `localhost/link-tracker-ai-agent:latest`

Также в директориях `bot/target`, `scrapper/target` и `ai-agent/target` должны быть собранные jar-файлы, потому что Dockerfile копируют `target/*.jar`.

## Порядок локального запуска

1. Собрать jar-файлы сервисов:

```powershell
.\mvnw.cmd -pl bot,scrapper,ai-agent -am package -DskipTests --define=jacoco.skip=true
```

2. Собрать Docker-образы:

```powershell
docker build -t localhost/link-tracker-bot:latest bot
docker build -t localhost/link-tracker-scrapper:latest scrapper
docker build -t localhost/link-tracker-ai-agent:latest ai-agent
```

3. Запустить e2e-тесты:

```powershell
.\mvnw.cmd -pl e2e-tests -am test
```

В тестах контейнеры поднимаются из фиксированных имен образов, см. `BaseE2ETest`.
Если образы не собрать заранее, Testcontainers попытается их скачать и тесты завершатся ошибкой `pull access denied`.

## CI

В GitLab CI эти шаги выполняются автоматически в `test` job:
- поднимается Docker daemon;
- собираются jar-файлы;
- собираются Docker-образы;
- запускается `mvn verify`.
