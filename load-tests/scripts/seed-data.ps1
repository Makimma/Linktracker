param(
    [long] $ChatIdStart = 900000000,
    [int] $ChatsCount = 1000,
    [int] $LinksPerChat = 100,
    [string] $ComposeService = "db",
    [string] $Database = "link_tracker",
    [string] $PostgresUser = $env:POSTGRES_USER
)

$ErrorActionPreference = "Stop"

if ([string]::IsNullOrWhiteSpace($PostgresUser)) {
    $PostgresUser = "postgres"
}

$scriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$sqlPath = Join-Path $scriptDir "seed-data.sql"

if (-not (Test-Path $sqlPath)) {
    throw "Seed SQL file not found: $sqlPath"
}

if (-not (Get-Command docker -ErrorAction SilentlyContinue)) {
    throw "Docker CLI was not found. Start Docker and make sure 'docker' is available in PATH."
}

$totalLinks = $ChatsCount * $LinksPerChat
Write-Host "Seeding load-test data into PostgreSQL..."
Write-Host "Database: $Database, compose service: $ComposeService, user: $PostgresUser"
Write-Host "Chats: $ChatsCount from $ChatIdStart, links per chat: $LinksPerChat, total links: $totalLinks"

$dockerArgs = @(
    "compose", "exec", "-T", $ComposeService, "psql",
    "-U", $PostgresUser,
    "-d", $Database,
    "-v", "ON_ERROR_STOP=1",
    "-v", "chat_id_start=$ChatIdStart",
    "-v", "chats_count=$ChatsCount",
    "-v", "links_per_chat=$LinksPerChat"
)

Get-Content -Raw $sqlPath | & docker @dockerArgs

if ($LASTEXITCODE -ne 0) {
    exit $LASTEXITCODE
}

Write-Host "Load-test data seed completed."
