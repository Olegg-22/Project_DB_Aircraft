$ErrorActionPreference = "Stop"

$mvn = Get-Command mvn -ErrorAction SilentlyContinue
if ($mvn) {
    & $mvn.Source javafx:run
    exit $LASTEXITCODE
}

$ideaMaven = "C:\Program Files\JetBrains\IntelliJ IDEA Community Edition 2024.3.3\plugins\maven\lib\maven3\bin\mvn.cmd"
if (Test-Path $ideaMaven) {
    & $ideaMaven javafx:run
    exit $LASTEXITCODE
}

Write-Error "Maven не найден. Откройте проект в IntelliJ IDEA как Maven-проект или установите Maven в PATH."
