param([int]$Port = 15183, [int]$BackendPort = 18103)
$ErrorActionPreference = 'Stop'
$workspaceRoot = [IO.Path]::GetFullPath((Join-Path $PSScriptRoot '../..'))
$frontendRoot = Join-Path $workspaceRoot 'frontend/admin-web'
$runtimeRoot = Join-Path $workspaceRoot '.runtime/medical-live'
$viteEntry = Join-Path $frontendRoot 'node_modules/vite/bin/vite.js'
if (-not (Test-Path -LiteralPath $viteEntry)) { throw '当前若依管理端依赖缺失，未自动安装。' }
if (Get-NetTCPConnection -LocalPort $Port -State Listen -ErrorAction SilentlyContinue) { throw "端口 $Port 已占用，未停止任何进程。" }
New-Item -ItemType Directory -Force -Path $runtimeRoot | Out-Null
$env:ADMIN_DEV_BACKEND_URL = "http://127.0.0.1:$BackendPort"
$env:VITE_APP_TITLE = '智慧医疗管理平台'
$env:PROJECT_VITE_CACHE_DIR = Join-Path $runtimeRoot 'admin-vite-cache'
$nodeExecutable = (Get-Command node -ErrorAction Stop).Source
$frontendProcess = Start-Process -FilePath $nodeExecutable -ArgumentList @($viteEntry, '--host', '127.0.0.1', '--port', "$Port", '--strictPort') -WorkingDirectory $frontendRoot -WindowStyle Hidden -RedirectStandardOutput (Join-Path $runtimeRoot 'admin.out.log') -RedirectStandardError (Join-Path $runtimeRoot 'admin.err.log') -PassThru
$state = @{ pid = $frontendProcess.Id; port = $Port; backendPort = $BackendPort; root = $frontendRoot; url = "http://127.0.0.1:$Port"; startedAt = (Get-Date).ToString('o') }
$state | ConvertTo-Json | Set-Content -LiteralPath (Join-Path $runtimeRoot 'admin-process.json') -Encoding utf8
$state | ConvertTo-Json -Compress
