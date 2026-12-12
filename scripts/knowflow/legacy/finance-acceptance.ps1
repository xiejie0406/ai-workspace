param(
  [switch]$SkipFrontend,
  [switch]$SkipBackendTests,
  [switch]$SkipBuild
)

$ErrorActionPreference = "Stop"

function Step($Name) {
  Write-Host ""
  Write-Host "==> $Name" -ForegroundColor Cyan
}

$RepoRoot = Split-Path -Parent $PSScriptRoot
$FrontendRoot = Join-Path $RepoRoot "yu-ai-agent-frontend"

Step "Finance acceptance environment"
Write-Host "Repo: $RepoRoot"
$JavaCmd = Get-Command java -ErrorAction SilentlyContinue
if ($JavaCmd) {
  Write-Host "Java:" (java -version 2>&1 | Select-Object -First 1)
} else {
  Write-Warning "java is not available in PATH. Maven wrapper may still work through JAVA_HOME."
}
$NodeCmd = Get-Command node -ErrorAction SilentlyContinue
if ($NodeCmd) {
  Write-Host "Node:" (node --version)
} else {
  Write-Warning "node is not available in PATH."
}
Write-Host "NPM:" (npm.cmd --version)

if (-not $env:ERP_MYSQL_URL) {
  Write-Warning "ERP_MYSQL_URL is not set. Local defaults from application.yml will be used."
}

if (-not $SkipBackendTests) {
  Step "Run finance backend rule tests"
  Push-Location $RepoRoot
  .\mvnw.cmd -q -Dtest="com.yupi.yuaiagent.knowflow.erp.finance.*Test" test
  Pop-Location
}

if (-not $SkipBuild) {
  Step "Compile backend"
  Push-Location $RepoRoot
  .\mvnw.cmd -q -DskipTests compile
  Pop-Location
}

if (-not $SkipFrontend) {
  Step "Build frontend"
  Push-Location $FrontendRoot
  npm.cmd run build
  Pop-Location
}

Step "Acceptance summary"
Write-Host "Finance acceptance baseline finished. Continue with docs/04-财务助手/第三阶段验收报告.md."
