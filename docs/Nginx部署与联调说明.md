# 「书屿」Nginx 配置与 JAR 联调部署手册

> **适用版本**：Nginx 1.22.0 + JDK 21 + Spring Boot 3.3.5 (`shuyu-books-1.0.0.jar`) + MySQL 9.1.0  
> **部署原则**：**配置文件完全隔离**，通过 Nginx `-p` / `-c` 参数加载仓库内独立配置 [shuyu.conf](../deploy/nginx/shuyu.conf)，不修改本机 Nginx 原目录中的 `conf/nginx.conf`、`html/` 及其他运行中的 Nginx 实例。

---

## 一、Nginx 在「书屿」架构中的职责

1. **静态资源托管**：监听统一 `80` 端口，直接响应 `frontend/` 下的 6 个原生 HTML 页面及 CSS / JS / 图片资源，并开启 `gzip` 压缩；
2. **反向代理与消除跨域**：将 `/api/**` 请求原样转发给本地后端 `http://127.0.0.1:8080`。配合 [common.js](../frontend/js/common.js#L15-L17) 的端口自适应判断，当用户通过 `http://localhost`（80 端口）访问时，`API_BASE` 自动设为相对路径 `"/api"`，实现前后端同源访问；
3. **接口文档统一代理**：将 `/swagger-ui/`、`/swagger-ui.html`、`/v3/api-docs` 代理至 `8080` 端口，支持通过 `http://localhost/swagger-ui/index.html` 调试接口；
4. **运行隔离与异常兜底**：使用独立的 `shuyu.pid`、`shuyu_access.log`、`shuyu_error.log`，不覆盖本机原有项目日志与 PID；当后端未就绪或异常超时时，由项目自建的 [50x.html](../deploy/nginx/50x.html) 古风致歉页兜底提示，彻底不依赖 Nginx 原目录的 `html/`。

---

## 二、核心配置说明（`deploy/nginx/shuyu.conf`）

关键配置要点如下：
- **静态资源匹配**：使用 `try_files $uri $uri/ =404;`（因「书屿」是多页面架构而非单页应用 SPA，缺失资源应返回 `404` 而非回退 `index.html`）；
- **保留 `/api/` 前缀**：`location ^~ /api/` 下直接配置 `proxy_pass http://127.0.0.1:8080;`（末尾**不加 `/`**，且**不使用** `rewrite ^/api/(.*)$ /$1 break;`），确保后端 `@RequestMapping("/api/...")` 路由精准匹配；
- **请求头透传**：设置 `Host`、`X-Real-IP`、`X-Forwarded-For`、`X-Forwarded-Proto`，便于后续日志追踪真实来源。

---

## 三、环境准备与一键启停操作

### 1. 确认环境与 PATH
本机 Nginx 位于 `F:\java_interlli\QianDuan\nginx-1.22.0-web`，已加入系统用户环境变量 `PATH`。新开终端可执行以下命令验证：
```powershell
nginx -v
java -version
mvn -v
```

### 2. 打包后端可执行 JAR
```powershell
cd "e:\作业\java'\JAVA——结课\backend"
mvn clean package
```
打包完成后将生成：`backend/target/shuyu-books-1.0.0.jar`（已由 `.gitignore` 忽略，不会污染 Git 仓库）。

### 3. 一键联动启动（JAR + 隔离式 Nginx 80 端口，CMD 可见窗口）
> 启动前请确认 `80` 与 `8080` 端口未被 IDE 或其他程序占用，且本机 `MySQL` 服务已启动。脚本会分别打开「`书屿后端 - Spring Boot 8080`」与「`书屿网关 - Nginx 80`」两个可见命令行窗口，便于直观观察运行命令与实时输出。

```cmd
:: 使用已有 JAR 直接启动
"e:\作业\java'\JAVA——结课\scripts\start_shuyu.cmd"

:: 或先重新执行 mvn clean package 再启动
"e:\作业\java'\JAVA——结课\scripts\start_shuyu.cmd" build
```

启动成功后可访问：
- **平台首页**：`http://localhost/`
- **健康检查**：`http://localhost/api/health`
- **在线接口文档**：`http://localhost/swagger-ui/index.html`

### 4. 一键停止（不影响本机其他 Nginx / 旧项目）
```cmd
"e:\作业\java'\JAVA——结课\scripts\stop_shuyu.cmd"
```

---

## 四、常用手动排查命令

```powershell
# 1. 单独校验「书屿」Nginx 配置语法
nginx -t -p "F:\java_interlli\QianDuan\nginx-1.22.0-web" -c "E:\作业\java'\JAVA——结课\deploy\nginx\shuyu.conf"

# 2. 查看 80 与 8080 端口监听状态
netstat -ano | Select-String ":80\s|:8080\s" | Select-String "LISTENING"

# 3. 查看 Nginx 访问日志与后端运行日志
Get-Content "F:\java_interlli\QianDuan\nginx-1.22.0-web\logs\shuyu_access.log" -Tail 20
Get-Content "F:\java_interlli\QianDuan\nginx-1.22.0-web\logs\shuyu_error.log" -Tail 20
Get-Content "F:\java_interlli\QianDuan\nginx-1.22.0-web\logs\shuyu_backend.out.log" -Tail 30
```
