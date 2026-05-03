param(
    [Parameter(Mandatory = $true)]
    [ValidateSet("no-cache", "valkey", "client-side")]
    [string] $Mode,

    [string] $BaseUrl = "http://localhost:8081",
    [long] $ChatIdStart = 900000000,
    [int] $ChatsCount = 1000,
    [int] $Vus = [Math]::Max([Environment]::ProcessorCount * 2, 1),
    [string] $RampUp = "1m",
    [string] $Duration = "5m",
    [int] $ReadsPerMutation = 100,
    [double] $SleepSeconds = 0,
    [string] $ResultsDir = "load-tests/results"
)

$ErrorActionPreference = "Stop"

if (-not (Get-Command k6 -ErrorAction SilentlyContinue)) {
    throw "k6 was not found. Install it first: https://grafana.com/docs/k6/latest/set-up/install-k6/"
}

$scriptPath = Join-Path "load-tests" "k6\links-cache-load-test.js"
if (-not (Test-Path $scriptPath)) {
    throw "k6 script was not found: $scriptPath"
}

New-Item -ItemType Directory -Force -Path $ResultsDir | Out-Null

$timestamp = Get-Date -Format "yyyyMMdd-HHmmss"
$summaryPath = Join-Path $ResultsDir "$Mode-$timestamp-summary.json"

$expectedScrapperEnv = switch ($Mode) {
    "no-cache" {
        "LINKS_CACHE_ENABLED=false; LINKS_CACHE_CLIENT_SIDE_ENABLED=false; SCHEDULER_ENABLED=false"
    }
    "valkey" {
        "LINKS_CACHE_ENABLED=true; LINKS_CACHE_CLIENT_SIDE_ENABLED=false; SCHEDULER_ENABLED=false"
    }
    "client-side" {
        "LINKS_CACHE_ENABLED=true; LINKS_CACHE_CLIENT_SIDE_ENABLED=true; SCHEDULER_ENABLED=false"
    }
}

Write-Host "Mode: $Mode"
Write-Host "Expected scrapper env: $expectedScrapperEnv"
Write-Host "Base URL: $BaseUrl"
Write-Host "VUs: $Vus, ramp-up: $RampUp, duration: $Duration, reads per mutation: $ReadsPerMutation"
Write-Host "Summary: $summaryPath"

$env:BASE_URL = $BaseUrl
$env:CHAT_ID_START = [string] $ChatIdStart
$env:CHATS_COUNT = [string] $ChatsCount
$env:VUS = [string] $Vus
$env:RAMP_UP = $RampUp
$env:DURATION = $Duration
$env:READS_PER_MUTATION = [string] $ReadsPerMutation
$env:SLEEP_SECONDS = [string] $SleepSeconds

& k6 run --summary-export $summaryPath $scriptPath

if ($LASTEXITCODE -ne 0) {
    exit $LASTEXITCODE
}

Write-Host "k6 run completed. Summary written to $summaryPath"
