param(
    [string]$SonarHost = "http://localhost:9000",
    [string]$SonarToken
)

function Get-MavenCommand {
    if ($env:OS -eq "Windows_NT" -and (Test-Path ".\mvnw.cmd")) {
        return ".\mvnw.cmd"
    }
    elseif (Test-Path "./mvnw") {
        return "./mvnw"
    }
    elseif (Get-Command mvn -ErrorAction SilentlyContinue) {
        return "mvn"
    }

    return $null
}

$MavenCmd = Get-MavenCommand
if (-not $MavenCmd) {
    Write-Error "Impossible de trouver Maven ou le wrapper mvnw. Assure-toi que mvnw est présent ou que mvn est dans le PATH."
    exit 1
}

if (-not $SonarToken) {
    Write-Error "Veuillez fournir un token Sonar via -SonarToken <TOKEN>."
    exit 1
}

Write-Host "==> Commande Maven utilisée : $MavenCmd" -ForegroundColor Yellow
Write-Host "==> Nettoyage et exécution des tests (JaCoCo)..." -ForegroundColor Cyan
& $MavenCmd clean verify
if ($LASTEXITCODE -ne 0) {
    Write-Error "Échec des tests Maven. Arrêt."
    exit $LASTEXITCODE
}

Write-Host "==> Envoi de l'analyse SonarQube..." -ForegroundColor Cyan
& $MavenCmd sonar:sonar "-Dsonar.host.url=$SonarHost" "-Dsonar.login=$SonarToken"
if ($LASTEXITCODE -ne 0) {
    Write-Error "Échec de l'analyse SonarQube."
    exit $LASTEXITCODE
}

Write-Host "Analyse terminée. Consultez $SonarHost pour les résultats." -ForegroundColor Green

