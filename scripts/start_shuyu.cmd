@echo off
chcp 65001 >nul
setlocal EnableExtensions

rem ============================================================================
rem 「书屿」一键联动启动脚本（CMD 版：后端 JAR + 隔离式 Nginx 80 端口）
rem 用法：
rem   start_shuyu.cmd          直接启动已有 JAR 与隔离式 Nginx
rem   start_shuyu.cmd build    先执行 mvn clean package 重新打包后再启动
rem ============================================================================

for %%I in ("%~dp0..") do set "PROJECT_ROOT=%%~fI"
set "BACKEND_DIR=%PROJECT_ROOT%\backend"
set "JAR_PATH=%BACKEND_DIR%\target\shuyu-books-1.0.0.jar"
set "NGINX_HOME=F:\java_interlli\QianDuan\nginx-1.22.0-web"
set "NGINX_EXE=%NGINX_HOME%\nginx.exe"
set "NGINX_CONF=%PROJECT_ROOT%\deploy\nginx\shuyu.conf"
set "NGINX_LOGS=%NGINX_HOME%\logs"
set "NGINX_PID=%NGINX_LOGS%\shuyu.pid"

if not exist "%NGINX_EXE%" (
    echo [错误] 未找到 Nginx 可执行文件：%NGINX_EXE%
    exit /b 1
)
if not exist "%NGINX_CONF%" (
    echo [错误] 未找到独立 Nginx 配置文件：%NGINX_CONF%
    exit /b 1
)
if not exist "%NGINX_LOGS%" mkdir "%NGINX_LOGS%" >nul 2>&1

if /I "%~1"=="build" goto do_build
if not exist "%JAR_PATH%" goto do_build
echo [1/4] 检测到已有后端 JAR：%JAR_PATH%
goto start_backend

:do_build
echo [1/4] 正在执行 Maven 打包（mvn clean package）...
pushd "%BACKEND_DIR%"
call mvn clean package
if errorlevel 1 (
    popd
    echo [错误] Maven 打包失败，请检查编译或测试输出。
    exit /b 1
)
popd

:start_backend
netstat -ano | findstr /C:":8080 " | findstr /C:"LISTENING" >nul 2>&1
if not errorlevel 1 (
    echo [2/4] 8080 端口已在监听中，跳过重复启动后端。
    goto check_nginx
)

echo [2/4] 正在新窗口启动后端 JAR（java -jar）...
start "书屿后端 - Spring Boot 8080" /D "%BACKEND_DIR%" cmd /k java -jar "%JAR_PATH%"

echo       等待后端 8080 端口 /api/health 就绪...
set /a WAIT_COUNT=0
:wait_health
set /a WAIT_COUNT+=1
curl.exe -sf "http://127.0.0.1:8080/api/health" >nul 2>&1
if not errorlevel 1 (
    echo       后端服务已就绪：http://127.0.0.1:8080
    goto check_nginx
)
if %WAIT_COUNT% GEQ 30 (
    echo [错误] 等待后端 8080 端口就绪超时，请查看“书屿后端 - Spring Boot 8080”窗口日志。
    exit /b 1
)
ping -n 2 127.0.0.1 >nul
goto wait_health

:check_nginx
echo [3/4] 正在校验隔离配置 shuyu.conf 语法...
"%NGINX_EXE%" -t -p "%NGINX_HOME%" -c "%NGINX_CONF%"
if errorlevel 1 (
    echo [错误] Nginx 配置校验失败，请检查：%NGINX_CONF%
    exit /b 1
)

netstat -ano | findstr /C:":80 " | findstr /C:"LISTENING" >nul 2>&1
if not errorlevel 1 (
    set "RUNNING_NPID="
    if exist "%NGINX_PID%" (
        for /f "usebackq delims=" %%P in ("%NGINX_PID%") do set "RUNNING_NPID=%%P"
    )
    if defined RUNNING_NPID (
        echo       检测到「书屿」Nginx 已在运行，执行热重载 reload...
        "%NGINX_EXE%" -p "%NGINX_HOME%" -c "%NGINX_CONF%" -s reload
        goto verify_all
    ) else (
        echo [错误] 80 端口已被其他程序占用，请先释放后再启动。
        exit /b 1
    )
)

echo [3/4] 正在新窗口启动隔离式 Nginx（80 端口）...
start "书屿网关 - Nginx 80" /D "%NGINX_HOME%" cmd /k call "%NGINX_EXE%" -p "%NGINX_HOME%" -c "%NGINX_CONF%" -g "daemon off;"

:verify_all
ping -n 2 127.0.0.1 >nul
echo [4/4] 正在验证 Nginx 80 端口与 /api 反向代理...
curl.exe -sf -o nul "http://localhost/"
if errorlevel 1 (
    echo [错误] 80 端口首页访问失败，请检查 %NGINX_LOGS%\shuyu_error.log
    exit /b 1
)
curl.exe -sf -o nul "http://localhost/api/health"
if errorlevel 1 (
    echo [错误] 80 端口 /api/health 反向代理失败，请检查 Nginx 与后端窗口日志。
    exit /b 1
)

echo.
echo === 「书屿」生产级联调环境启动成功 ===
echo 前端统一入口 : http://localhost/          [HTTP 200]
echo 健康检查接口 : http://localhost/api/health [HTTP 200]
echo Swagger 文档 : http://localhost/swagger-ui/index.html
echo 停止服务命令 : "%~dp0stop_shuyu.cmd"
endlocal