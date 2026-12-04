<#
.SYNOPSIS
    「书屿」项目联调停止脚本（精准停止「书屿」Nginx 与后端 JAR，不影响本机其他 Nginx/Java 实例）
#>

$ErrorActionPreference = "Continue"

$ProjectRoot    = Split-Path -Parent $PSScriptRoot
$NginxHome      = "F:\java_interlli\QianDuan\nginx-1.22.0-web"
$NginxExe       = Join-Path $NginxHome "nginx.exe"
$NginxConf      = Join-Path $ProjectRoot "deploy\nginx\shuyu.conf"
$NginxLogs      = Join-Path $NginxHome "logs"
$NginxPidFile   = Join-Path $NginxLogs "shuyu.pid"
$BackendPidFile = Join-Path $NginxLogs "shuyu_backend.pid"

# 1. 优雅停止「书屿」独立 Nginx（通过专用 -c 配置与 shuyu.pid）
if (Test-Path $NginxPidFile) {
    Write-Host "[1/2] 正在优雅停止「书屿」Nginx 服务..." -ForegroundColor Cyan
    & $NginxExe -p $NginxHome -c $NginxConf -s quit 2>$null
    for ($i = 0; $i -lt 10; $i++) {
        Start-Sleep -Milliseconds 300
        if (-not (Test-Path $NginxPidFile)) { break }
    }
    if (Test-Path $NginxPidFile) {
        $rawNpid = Get-Content $NginxPidFile -Raw -ErrorAction SilentlyContinue
        $npid = if ($rawNpid) { $rawNpid.Trim() } else { "" }
        if ($npid) {
            Stop-Process -Id $npid -Force -ErrorAction SilentlyContinue
        }
        Remove-Item $NginxPidFile -Force -ErrorAction SilentlyContinue
    }
    Write-Host "      「书屿」Nginx 已停止（其他 Nginx 实例未受影响）。" -ForegroundColor Green
} else {
    Write-Host "[1/2] 未检测到运行中的「书屿」Nginx（shuyu.pid 不存在）。" -ForegroundColor Yellow
}

# 2. 停止「书屿」后端 JAR 进程
$stoppedBackend = $false
if (Test-Path $BackendPidFile) {
    $rawBpid = Get-Content $BackendPidFile -Raw -ErrorAction SilentlyContinue
    $bpid = if ($rawBpid) { $rawBpid.Trim() } else { "" }
    if ($bpid -and (Get-Process -Id $bpid -ErrorAction SilentlyContinue)) {
        Write-Host "[2/2] 正在停止后端 JAR 进程（PID: $bpid）..." -ForegroundColor Cyan
        Stop-Process -Id $bpid -Force -ErrorAction SilentlyContinue
        $stoppedBackend = $true
    }
    Remove-Item $BackendPidFile -Force -ErrorAction SilentlyContinue
}

# 兜底按命令行精准匹配 shuyu-books-1.0.0.jar
$jarProcs = Get-CimInstance Win32_Process -Filter "Name='java.exe'" -ErrorAction SilentlyContinue |
    Where-Object { $_.CommandLine -like "*shuyu-books-1.0.0.jar*" }
foreach ($p in $jarProcs) {
    Write-Host "[2/2] 正在清理残留后端 JAR 进程（PID: $($p.ProcessId)）..." -ForegroundColor Cyan
    Stop-Process -Id $p.ProcessId -Force -ErrorAction SilentlyContinue
    $stoppedBackend = $true
}

if ($stoppedBackend) {
    Write-Host "      后端 JAR 服务已停止。" -ForegroundColor Green
} else {
    Write-Host "[2/2] 未检测到运行中的「书屿」后端 JAR 进程。" -ForegroundColor Yellow
}
