param([switch]$FrontendOnly, [switch]$BackendOnly, [switch]$H5Only, [string]$H5Root)
$ErrorActionPreference = 'Stop'
$taskRoot = (Resolve-Path (Join-Path $PSScriptRoot '../..')).Path
$taskRuntime = Join-Path $taskRoot '.runtime/mixun-verification'
$taskPrivate = Join-Path $taskRuntime ('private-' + [guid]::NewGuid().ToString('N'))
New-Item -ItemType Directory -Path $taskPrivate | Out-Null
$taskSid = [System.Security.Principal.WindowsIdentity]::GetCurrent().User.Value
& icacls.exe $taskPrivate /inheritance:r /grant:r "*$($taskSid):(OI)(CI)F" '*S-1-5-18:(OI)(CI)F' | Out-Null
if ($LASTEXITCODE -ne 0) { throw '本地运行日志私有权限设置失败' }
$taskProcesses = @()
function Assert-FreePort([int]$port) {
  if (Get-NetTCPConnection -LocalPort $port -State Listen -ErrorAction SilentlyContinue) { throw "端口$port已占用，不停止已有进程" }
}
if ($H5Only -and ($FrontendOnly -or $BackendOnly)) { throw 'H5Only不能和其他启动范围混用' }
if (-not $FrontendOnly -and -not $H5Only) {
  Assert-FreePort 8096
  $taskPackage = Get-Content -Raw -Encoding UTF8 (Join-Path $taskRoot '文档/项目/密询社交项目/证据/后端兼容检查/本地启动包.json') | ConvertFrom-Json
  $taskJar = Join-Path $taskRoot $taskPackage.runtimeJar
  if ((Get-FileHash -LiteralPath $taskJar -Algorithm SHA256).Hash.ToLowerInvariant() -ne $taskPackage.runtimeJarSha256) { throw '启动包哈希不符' }
  Get-Content -Encoding UTF8 (Join-Path $taskRoot '.env') | ForEach-Object {
    if ($_ -match '^\s*(RUOYI_[A-Z0-9_]+)=(.*)$') {
      $taskName = $Matches[1]; $taskValue = $Matches[2].Trim().Trim('"').Trim("'")
      if ($taskValue) { [Environment]::SetEnvironmentVariable($taskName, $taskValue, 'Process') }
    }
  }
  foreach ($taskBusiness in @('INTERVIEW','FASHION','ADEN','APS','AIPICTURE','AIPPT','PAISMART','PAIFLOW','PAICLI','PAIAGENT','MEDICAL','KNOWFLOW')) {
    [Environment]::SetEnvironmentVariable("$($taskBusiness)_ENABLED", 'false', 'Process')
  }
  $env:MIXUN_ENABLED = 'true'; $env:MIXUN_DATABASE_SOURCE = 'ruoyi'; $env:MIXUN_DATABASE_SCHEMA = 'ry-vue'
  $taskArgs = @('-Xmx1024m','-jar',('"' + $taskJar + '"'),'--spring.profiles.active=druid,local',
    '--server.port=8096','--server.address=127.0.0.1','--spring.quartz.auto-startup=false','--spring.quartz.job-store-type=memory',
    '--mixun.enabled=true','--mixun.database.source=ruoyi','--mixun.database.schema=ry-vue','--mixun.external.sms-enabled=false',
    '--mixun.content.nearby-publish-mode=LOCAL_DIRECT')
  $taskProcess = Start-Process -FilePath (Get-Command java).Source -ArgumentList $taskArgs -WorkingDirectory $taskRoot -WindowStyle Hidden -PassThru -RedirectStandardOutput (Join-Path $taskPrivate 'backend.out.log') -RedirectStandardError (Join-Path $taskPrivate 'backend.err.log')
  $taskProcesses += @{name='密询后台';pid=$taskProcess.Id;port=8096;jarHash=$taskPackage.runtimeJarSha256}
}
if (-not $BackendOnly) {
  Assert-FreePort 9096
  if (-not $H5Only) { Assert-FreePort 15179 }
  $taskH5 = if ($H5Root) { (Resolve-Path -LiteralPath $H5Root).Path } else { Join-Path $taskRoot 'miniapp/mixun-mobile/dist/build/h5' }
  if ($H5Root -and -not $taskH5.StartsWith((Join-Path $taskRuntime 'h5-ready-'),[StringComparison]::OrdinalIgnoreCase)) { throw 'H5快照必须在本次运行目录内' }
  if (-not (Test-Path (Join-Path $taskH5 'index.html'))) { throw 'H5构建产物不存在' }
  $taskProcess = Start-Process -FilePath (Get-Command python).Source -ArgumentList @('-m','http.server','9096','--bind','127.0.0.1','--directory',('"' + $taskH5 + '"')) -WorkingDirectory $taskRoot -WindowStyle Hidden -PassThru -RedirectStandardOutput (Join-Path $taskPrivate 'h5.out.log') -RedirectStandardError (Join-Path $taskPrivate 'h5.err.log')
  $taskProcesses += @{name='小程序H5';pid=$taskProcess.Id;port=9096;root=$taskH5}
  if (-not $H5Only) {
  $env:ADMIN_DEV_BACKEND_URL = 'http://127.0.0.1:8096'
  $env:PROJECT_VITE_CACHE_DIR = Join-Path $taskRuntime 'vite-cache'
  $taskVite = Join-Path $taskRoot 'frontend/admin-web/node_modules/vite/bin/vite.js'
  $taskProcess = Start-Process -FilePath (Get-Command node).Source -ArgumentList @(('"' + $taskVite + '"'),'--host','127.0.0.1','--port','15179','--strictPort') -WorkingDirectory (Join-Path $taskRoot 'frontend/admin-web') -WindowStyle Hidden -PassThru -RedirectStandardOutput (Join-Path $taskPrivate 'admin.out.log') -RedirectStandardError (Join-Path $taskPrivate 'admin.err.log')
  $taskProcesses += @{name='若依管理端';pid=$taskProcess.Id;port=15179}
  }
}
$taskResult = @{processes=$taskProcesses;privateLogDirectory=$taskPrivate;status='已启动进程，待核对就绪，不代表业务通过'}
$taskRecord = Join-Path $taskRuntime ('launch-' + [DateTime]::UtcNow.ToString('yyyyMMdd-HHmmss') + '.json')
$taskResult | ConvertTo-Json -Depth 5 | Set-Content -Encoding UTF8 -LiteralPath $taskRecord
$taskResult | ConvertTo-Json -Depth 5
