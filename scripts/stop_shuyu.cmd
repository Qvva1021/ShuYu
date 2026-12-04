@echo off
chcp 65001 >nul
setlocal EnableExtensions

rem ============================================================================
rem 「书屿」一键停止脚本（CMD 版：精准停止「书屿」Nginx 与后端 JAR）
rem ============================================================================

for %%I in ("%~dp0..") do set "PROJECT_ROOT=%%~fI"
set "NGINX_HOME=F:\java_interlli\QianDuan\nginx-1.22.0-web"
set "NGINX_EXE=%NGINX_HOME%\nginx.exe"
set "NGINX_CONF=%PROJECT_ROOT%\deploy\nginx\shuyu.conf"
set "NGINX_PID=%NGINX_HOME%\logs\shuyu.pid"

if exist "%NGINX_PID%" (
    echo [1/2] 正在优雅停止「书屿」Nginx 服务...
    "%NGINX_EXE%" -p "%NGINX_HOME%" -c "%NGINX_CONF%" -s quit >nul 2>&1
    ping -n 2 127.0.0.1 >nul
    if exist "%NGINX_PID%" (
        for /f "usebackq delims=" %%P in ("%NGINX_PID%") do (
            if not "%%P"=="" taskkill /PID %%P /F >nul 2>&1
        )
        del /f /q "%NGINX_PID%" >nul 2>&1
    )
    echo       「书屿」Nginx 已停止（其他 Nginx 实例未受影响）。
) else (
    echo [1/2] 未检测到运行中的「书屿」Nginx（shuyu.pid 不存在）。
)

echo [2/2] 正在停止「书屿」后端 JAR 进程...
powershell -NoProfile -Command "$procs = Get-CimInstance Win32_Process -Filter \"Name='java.exe'\" -ErrorAction SilentlyContinue | Where-Object { $_.CommandLine -like '*shuyu-books-1.0.0.jar*' }; if ($procs) { foreach ($p in $procs) { Stop-Process -Id $p.ProcessId -Force -ErrorAction SilentlyContinue; Write-Output ('      已停止后端 JAR 进程（PID: ' + $p.ProcessId + '）') } } else { Write-Output '      未检测到运行中的「书屿」后端 JAR 进程。' }"

taskkill /FI "WINDOWTITLE eq 书屿后端 - Spring Boot 8080*" /F >nul 2>&1
taskkill /FI "WINDOWTITLE eq 书屿网关 - Nginx 80*" /F >nul 2>&1

echo === 「书屿」服务已全部停止 ===
endlocal