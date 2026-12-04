<#
.SYNOPSIS
    「书屿」项目一键联调启动脚本（打包产物 JAR + 隔离式 Nginx 80 端口）
.DESCRIPTION
    1. 校验并启动后端可执行 JAR（默认监听 8080 端口），等待 /api/health 就绪；
    2. 使用项目独立配置 deploy/nginx/shuyu.conf 启动本机 Nginx（监听 80 端口），
       完全不修改 Nginx 原目录中的 conf/nginx.conf 与 html/ 目录。
.PARAMETER Build
    启动前先执行 mvn clean package 重新打包后端 JAR。
#>
param(
    [switch]$Build
)

$ErrorActionPreference = "Stop"

$ProjectRoot = Split-Path -Parent $PSScriptRoot
$BackendDir  = Join-Path $ProjectRoot "backend"
$JarPath     = Join-Path $BackendDir "target\shuyu-books-1.0.0.jar"
$NginxHome   = "F:\java_interlli\QianDuan\nginx-1.22.0-web"
$NginxExe    = Join-Path $NginxHome "nginx.exe"
$NginxConf   = Join-Path $ProjectRoot "deploy\nginx\shuyu.conf"
$NginxLogs   = Join-Path $NginxHome "logs"
$BackendPidFile = Join-Path $NginxLogs "shuyu_backend.pid"
$BackendOutLog  = Join-Path $NginxLogs "shuyu_backend.out.log"
$BackendErrLog  = Join-Path $NginxLogs "shuyu_backend.err.log"
$NginxPidFile   = Join-Path $NginxLogs "shuyu.pid"

if (-not (Test-Path $NginxExe)) {
    throw "未找到 Nginx 可执行文件：$NginxExe"
}
if (-not (Test-Path $NginxConf)) {
    throw "未找到独立 Nginx 配置文件：$NginxConf"
}
if (-not (Test-Path $NginxLogs)) {
    New-Item -ItemType Directory -Path $NginxLogs -Force | Out-Null
}

# 1. 如指定 -Build 或尚未生成 JAR，则执行 Maven 打包
if ($Build -or -not (Test-Path $JarPath)) {
    Write-Host "[1/4] 正在执行 Maven 打包（mvn clean package）..." -ForegroundColor Cyan
    Push-Location $BackendDir
    try {
        & mvn clean package
        if ($LASTEXITCODE -ne 0) {
            throw "Maven 打包失败，请检查编译或测试输出。"
        }
    } finally {
        Pop-Location
    }
} else {
    Write-Host "[1/4] 检测到已有后端 JAR：$JarPath" -ForegroundColor Green
}

# 2. 启动后端 JAR（如 8080 已被占用则跳过或提示）
$port8080 = Get-NetTCPConnection -LocalPort 8080 -State Listen -ErrorAction SilentlyContinue
if ($port8080) {
    $existingPid = ($port8080 | Select-Object -First 1).OwningProcess
    Write-Host "[2/4] 8080 端口已在监听中（PID: $existingPid），跳过重复启动。" -ForegroundColor Yellow
} else {
    Write-Host "[2/4] 正在后台启动后端 JAR（java -jar）..." -ForegroundColor Cyan
    $javaProc = Start-Process -FilePath "java" `
        -ArgumentList @("-jar", $JarPath) `
        -WorkingDirectory $BackendDir `
        -RedirectStandardOutput $BackendOutLog `
        -RedirectStandardError $BackendErrLog `
        -WindowStyle Hidden `
        -PassThru
    Set-Content -Path $BackendPidFile -Value $javaProc.Id -Encoding ASCII

    # 等待 /api/health 就绪（最多 30 秒）
    $ready = $false
    for ($i = 0; $i -lt 30; $i++) {
        Start-Sleep -Seconds 1
        if ($javaProc.HasExited) {
            throw "后端进程异常退出（ExitCode: $($javaProc.ExitCode)），请检查日志：$BackendOutLog / $BackendErrLog"
        }
        try {
            $resp = Invoke-WebRequest -Uri "http://127.0.0.1:8080/api/health" -UseBasicParsing -TimeoutSec 2
            if ($resp.StatusCode -eq 200) {
                $ready = $true
                break
            }
        } catch {
            # 等待春芽初绽中
        }
    }
    if (-not $ready) {
        throw "等待后端 8080 端口就绪超时，请检查日志：$BackendOutLog"
    }
    Write-Host "      后端服务已就绪（PID: $($javaProc.Id)，http://127.0.0.1:8080）" -ForegroundColor Green
}

# 3. 校验并启动隔离式 Nginx（80 端口）
Write-Host "[3/4] 正在校验隔离配置 shuyu.conf 语法..." -ForegroundColor Cyan
& $NginxExe -t -p $NginxHome -c $NginxConf
if ($LASTEXITCODE -ne 0) {
    throw "Nginx 配置校验失败，请检查 $NginxConf"
}

if (Test-Path $NginxPidFile) {
    $rawPid = Get-Content $NginxPidFile -Raw -ErrorAction SilentlyContinue
    $nginxPid = if ($rawPid) { $rawPid.Trim() } else { "" }
    $nginxAlive = $nginxPid -and (Get-Process -Id $nginxPid -ErrorAction SilentlyContinue)
    if ($nginxAlive) {
        Write-Host "      检测到「书屿」Nginx 已在运行（PID: $nginxPid），执行热重载 reload..." -ForegroundColor Yellow
        & $NginxExe -p $NginxHome -c $NginxConf -s reload
    } else {
        Remove-Item $NginxPidFile -Force -ErrorAction SilentlyContinue
        $port80 = Get-NetTCPConnection -LocalPort 80 -State Listen -ErrorAction SilentlyContinue
        if ($port80) {
            $p80Pid = ($port80 | Select-Object -First 1).OwningProcess
            throw "80 端口已被其他进程（PID: $p80Pid）占用，请先释放后再启动。"
        }
        Start-Process -FilePath $NginxExe -ArgumentList @("-p", $NginxHome, "-c", $NginxConf) -WindowStyle Hidden
    }
} else {
    $port80 = Get-NetTCPConnection -LocalPort 80 -State Listen -ErrorAction SilentlyContinue
    if ($port80) {
        $p80Pid = ($port80 | Select-Object -First 1).OwningProcess
        throw "80 端口已被其他进程（PID: $p80Pid）占用，请先释放后再启动。"
    }
    Start-Process -FilePath $NginxExe -ArgumentList @("-p", $NginxHome, "-c", $NginxConf) -WindowStyle Hidden
}

Start-Sleep -Seconds 1

# 4. 联合健康检查
Write-Host "[4/4] 正在验证 Nginx 80 端口与 /api 反向代理..." -ForegroundColor Cyan
$frontResp = Invoke-WebRequest -Uri "http://localhost/" -UseBasicParsing -TimeoutSec 5
$apiResp   = Invoke-WebRequest -Uri "http://localhost/api/health" -UseBasicParsing -TimeoutSec 5

Write-Host ""
Write-Host "=== 「书屿」生产级联调环境启动成功 ===" -ForegroundColor Green
Write-Host "前端统一入口 : http://localhost/          (HTTP $($frontResp.StatusCode))"
Write-Host "健康检查接口 : http://localhost/api/health (HTTP $($apiResp.StatusCode))"
Write-Host "Swagger 文档 : http://localhost/swagger-ui/index.html"
Write-Host "停止服务命令 : powershell -ExecutionPolicy Bypass -File `"$PSScriptRoot\stop_shuyu.ps1`""
