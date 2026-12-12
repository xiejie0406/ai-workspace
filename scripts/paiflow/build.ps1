[CmdletBinding()]
param(
    [ValidateSet('Center', 'JavaWorker', 'PythonWorker', 'Web')]
    [string[]]$Components = @('Center', 'JavaWorker', 'PythonWorker', 'Web'),
    [switch]$Offline,
    [switch]$IsolatedCenter,
    [string]$Python = 'python'
)

# 只构建源码产物，不启动服务、不安装包、不执行 SQL、不修改运行目录。
$ErrorActionPreference = 'Stop'
$workspace = [IO.Path]::GetFullPath((Join-Path $PSScriptRoot '../..'))
$output = Join-Path $workspace '.runtime/paiflow/source-build'
New-Item -ItemType Directory -Path $output -Force | Out-Null
$results = [Collections.Generic.List[object]]::new()

function Invoke-ComponentBuild {
    param([string]$Name, [string]$Directory, [string]$Command, [string[]]$Arguments)
    $log = Join-Path $output "$Name.log"
    $started = [DateTime]::UtcNow.ToString('o')
    $code = 1
    Push-Location $Directory
    try {
        & $Command @Arguments *> $log
        $code = $LASTEXITCODE
    } catch {
        $_ | Out-File -LiteralPath $log -Append -Encoding utf8
    } finally {
        Pop-Location
    }
    $results.Add([ordered]@{
        component = $Name; startedUtc = $started; finishedUtc = [DateTime]::UtcNow.ToString('o')
        exitCode = $code; log = $log; command = $Command; arguments = $Arguments
    })
    Write-Host "$Name : exit=$code ($log)"
}

$mavenArguments = @()
if ($Offline) { $mavenArguments += '-o' }
if ($Components -contains 'Center') {
    # 通过真实若依 reactor 构建 admin 及中心依赖，不能以私有 POM 代替集成结果。
    $centerArguments = $mavenArguments
    if ($IsolatedCenter) {
        $centerArguments += @('-Ppaiflow-isolated-check', "-Dpaiflow.check.output-root=$(Join-Path $output 'center')")
    }
    Invoke-ComponentBuild 'Center' $workspace 'mvn' ($centerArguments + @(
        '-f', 'ruoyi-backend/pom.xml', '-pl', 'ruoyi-admin', '-am', '-Dmaven.test.skip=true', 'package'
    ))
}
if ($Components -contains 'JavaWorker') {
    # Java 21 独立 Worker 保持独立产物，不加入 Java 中心的运行 classpath。
    Invoke-ComponentBuild 'JavaWorker' $workspace 'mvn' ($mavenArguments + @(
        '-f', 'ruoyi-backend/paiflow-worker-java/pom.xml', '-Dmaven.test.skip=true', 'package'
    ))
}
if ($Components -contains 'PythonWorker') {
    $wheelArguments = @('-m', 'pip', 'wheel', '--no-deps', '--no-build-isolation', '--wheel-dir',
        (Join-Path $output 'wheels'), '.')
    if ($Offline) { $wheelArguments += '--no-index' }
    Invoke-ComponentBuild 'PythonWorker' (Join-Path $workspace 'python/paiflow-runtime') $Python $wheelArguments
}
if ($Components -contains 'Web') {
    Invoke-ComponentBuild 'Web' (Join-Path $workspace 'frontend/paiflow-web') 'npm' @('run', 'build')
}

$manifest = [ordered]@{
    schemaVersion = 1; generatedUtc = [DateTime]::UtcNow.ToString('o')
    scope = '源码构建；未启动服务、未安装、未执行数据库迁移；不代表业务验收'
    results = @($results.ToArray())
}
$manifest | ConvertTo-Json -Depth 8 | Set-Content -LiteralPath (Join-Path $output 'result.json') -Encoding utf8
if (@($results | Where-Object { $_.exitCode -ne 0 }).Count -gt 0) { exit 1 }
