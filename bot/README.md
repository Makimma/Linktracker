# Bot Module

Модуль `bot` — Telegram-бот для первого этапа проекта LinkTracker.

## Инструкция для ассистента: запуск и проверка `bot`

### 1. Требования

- JDK 25+
- Maven 3.9.12+ (или запуск через Maven Wrapper `mvnw`)

### 2. Настройка токена Telegram

Токен хранится во внешнем конфиге `bot/telegram-token.env`:

```properties
APP_TELEGRAM_TOKEN=<your_telegram_bot_token>
```

Файл `.env` игнорируется git.

### 3. Запуск бота

Windows (PowerShell):

```powershell
$env:APP_TELEGRAM_TOKEN="<your_telegram_bot_token>"
.\mvnw.cmd -f .\bot\pom.xml spring-boot:run
```

Linux/macOS:

```bash
export APP_TELEGRAM_TOKEN="<your_telegram_bot_token>"
./mvnw -f ./bot/pom.xml spring-boot:run
```

### 4. Сборка и тесты

Запуск тестов модуля `bot`:

Windows:

```powershell
.\mvnw.cmd -f .\bot\pom.xml test -DskipITs
```

Linux/macOS:

```bash
./mvnw -f ./bot/pom.xml test -DskipITs
```

Запустить полную проверку проекта:

Windows:

```powershell
.\mvnw.cmd clean verify
```

Linux/macOS:

```bash
./mvnw clean verify
```

### 5. Что реализовано в `bot`

- Команда `/start`
- Команда `/help`
- Обработка неизвестных команд
- Автоматическая регистрация меню команд в Telegram через `setMyCommands`
- Unit + blackbox тесты для базовых сценариев команд

### 6. Полезные ссылки

- Общая справка по проекту: [../HELP.md](../HELP.md)

