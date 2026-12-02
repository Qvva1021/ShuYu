# 「书屿」系统架构图与数据库 ER 图设计文档

> 项目名称：**书屿**（中文经典文学目录与阅读书架平台）  
> 文档用途：第二次课堂系统设计与后续答辩汇报底稿（严格对齐 `sql/schema.sql` 与已入库数据结构）

---

## 一、系统总体分层架构图

本系统采用 **Nginx 统一 80 端口入口 + 原生前端多页面 + Spring Boot 3 严格三层架构 + MySQL 9.1.0 + Python 离线清洗管线** 的 B/S 架构，兼顾并发代理规范与公版数据合规要求。

```mermaid
flowchart TB
    subgraph Client["表现层 · 浏览器端（原生 HTML / CSS / JS + Fetch）"]
        P_INDEX["首页 index.html\n顶栏检索 · 轮播海报 · 榜单前五 · 底部数据源致谢"]
        P_SEARCH["检索结果页 search.html\n书名/作者/朝代筛选 · 拼音首字母 A-Z 排序"]
        P_RANK["排行榜页 ranking.html\n书架热度榜 · 字数榜 · 章节榜"]
        P_SHELF["个人书架页 bookshelf.html\n想读/在读/已读 · 章节进度百分比"]
        P_LOGIN["登录注册页 login.html\n读者/管理员身份分流"]
        P_ADMIN["管理后台页 admin.html\n管理员直达 · 图书增删改查"]
        THEME["全局公共能力\n右上角白天/黑夜主题切换 · JWT 本地鉴权拦截"]
    end

    subgraph Gateway["统一接入层 · Nginx 1.22.0（唯一 80 端口入口）"]
        NGINX_STATIC["静态资源托管 /\n映射 frontend/ 目录页面与样式脚本"]
        NGINX_PROXY["反向代理 /api/**\n转发至后端 127.0.0.1:8080"]
    end

    subgraph Backend["应用服务层 · Spring Boot 3（JDK 21 · 严格三层架构）"]
        SWAGGER["SpringDoc OpenAPI\n/swagger-ui/index.html"]
        INTERCEPTOR["WebMvc 拦截器 & 全局异常\nJWT 校验 · 角色权限控制 · Result 统一响应"]
        CTRL["Controller 控制层\nAuthController · BookController · BookshelfController · AdminBookController"]
        SVC["Service 业务层\n注册登录校验 · 多维检索与首字母排序 · 进度计算 · 榜单统计 · 图书管理"]
        MAPPER["Mapper 持久层（MyBatis）\nSysUserMapper · BookMapper · UserBookshelfMapper"]
    end

    subgraph DataLayer["数据与离线采集层"]
        MYSQL[("MySQL 9.1.0 · shuyu_books\nsys_user · book · user_bookshelf\nutf8mb4_unicode_ci")]
        RAW["开源数据源 zhanyao/bqgmz-catalog\n96,220 条公版书目元数据（不含正文）"]
        PY["Python 3.13.5 清洗脚本（.venv）\n语种过滤 · 拼音首字母提取 · MD5 指纹去重 → 4,373 条入库"]
    end

    Client -->|"HTTP :80"| Gateway
    NGINX_PROXY -->|"HTTP :8080"| INTERCEPTOR
    SWAGGER -.->|"扫描注解生成文档"| CTRL
    INTERCEPTOR --> CTRL
    CTRL --> SVC
    SVC --> MAPPER
    MAPPER -->|"JDBC / MyBatis"| MYSQL
    RAW -->|"books.csv"| PY
    PY -->|"pymysql 批量 Upsert"| MYSQL
```

---

## 二、页面导航与权限分流图（方案 A）

系统采用**「公开浏览 + 互动登录拦截 + 管理员直达后台」**的体验设计，并在首页页脚显著标注与感谢数据源来源：

```mermaid
flowchart LR
    START["访问网站首页 index.html\n顶部：Logo/书屿/排行榜 · 中间搜索框 · 右上角登录注册 & 日夜切换\n中部：主题轮播海报 · 下部：排行榜 & 按朝代热门前五\n底部页脚：感谢 zhanyao/bqgmz-catalog 及上游公版来源署名"]

    START -->|"点击搜索"| SEARCH["检索结果页 search.html\n书名/作者/朝代 · 首字母排序"]
    START -->|"点击排行榜"| RANK["排行榜页 ranking.html"]
    START -->|"点击加入书架 / 我的书架 / 记录进度"| AUTH_CHECK{"是否已登录 JWT?"}

    AUTH_CHECK -->|"未登录"| LOGIN["登录注册页 login.html"]
    AUTH_CHECK -->|"已登录普通读者"| SHELF["个人书架页 bookshelf.html\n状态切换 · 章节进度百分比 · 跳转原书外链"]

    START -->|"点击右上角登录/注册"| LOGIN
    LOGIN -->|"普通读者 USER 登录成功"| START
    LOGIN -->|"管理员 ADMIN 登录成功"| ADMIN["图书管理后台 admin.html\n直达简洁增删改查界面"]
```

---

## 三、数据库概念与物理 ER 图

数据库名称：`shuyu_books`（字符集 `utf8mb4`，排序规则 `utf8mb4_unicode_ci`）。  
核心包含 3 张表：`sys_user`（用户）与 `book`（经典图书）通过 `user_bookshelf`（个人书架与阅读进度）构成带阅读状态属性的多对多关系。

```mermaid
erDiagram
    sys_user {
        BIGINT id PK "用户主键（自增）"
        VARCHAR(50) username UK "登录账号（唯一）"
        VARCHAR(100) password_hash "BCrypt 密码摘要"
        VARCHAR(50) nickname "用户昵称"
        VARCHAR(20) role "角色：USER / ADMIN"
        TINYINT status "状态：1正常 0禁用"
        DATETIME created_at "创建时间"
        DATETIME updated_at "更新时间"
    }

    book {
        BIGINT id PK "图书主键（自增）"
        VARCHAR(32) source_uid UK "原始12位十六进制ID"
        VARCHAR(255) title "书名"
        CHAR(1) title_initial "拼音首字母 A-Z 或 #"
        VARCHAR(512) title_pinyin "书名全拼（二次排序）"
        VARCHAR(150) author "作者"
        VARCHAR(32) dynasty "朝代"
        VARCHAR(16) language "语种代码（zh）"
        VARCHAR(32) country "国家/地区"
        VARCHAR(16) chapter_unit "章节单位（篇/卷/回/首/章）"
        INT chapter_count "总章节数"
        BIGINT word_count "总字数"
        VARCHAR(128) source_site "来源库（分号分隔）"
        VARCHAR(512) source_url "公共领域原书外链"
        CHAR(32) fingerprint UK "标准化书名+作者 MD5 去重指纹"
        INT shelf_count "加入书架人数（热度统计）"
        TINYINT status "状态：1上架 0下架"
        DATETIME created_at "入库时间"
        DATETIME updated_at "更新时间"
    }

    user_bookshelf {
        BIGINT id PK "书架记录主键（自增）"
        BIGINT user_id FK "用户ID（关联 sys_user.id）"
        BIGINT book_id FK "图书ID（关联 book.id）"
        VARCHAR(20) read_status "阅读状态：WANT / READING / FINISHED"
        INT current_chapter "当前已读章节数"
        DECIMAL(5_2) progress_percent "阅读进度百分比（0.00~100.00）"
        DATETIME created_at "加入书架时间"
        DATETIME updated_at "进度更新时间"
    }

    sys_user ||--o{ user_bookshelf : "拥有个人书架记录 (uk_user_book)"
    book ||--o{ user_bookshelf : "被读者加入书架并记录进度"
```

---

## 四、核心索引与设计要点说明

| 表名 | 索引名 / 约束 | 作用说明 |
| :--- | :--- | :--- |
| `sys_user` | `uk_sys_user_username` | 保证登录账号全局唯一，加速登录查询 |
| `book` | `uk_book_source_uid`、`uk_book_fingerprint` | 防止原始数据源重复导入及同书同作者重复录入 |
| `book` | `idx_book_title`、`idx_book_author`、`idx_book_dynasty` | 支撑检索页按书名、作者、朝代筛选 |
| `book` | `idx_book_initial (title_initial, title_pinyin)` | 支撑“按书名拼音首字母 A–Z 排序”毫秒级查询 |
| `book` | `idx_book_rank_shelf`、`idx_book_rank_words`、`idx_book_rank_chapters` | 支撑首页及排行榜页的书架热度榜、字数榜、章节榜与按朝代前五 |
| `user_bookshelf` | `uk_user_book (user_id, book_id)` | 保证同一用户不会重复收藏同一本书 |
| `user_bookshelf` | `idx_shelf_user_status (user_id, read_status, updated_at)` | 加速个人书架按“想读 / 在读 / 已读”分组展示 |

---

## 五、数据源致谢与合规标注设计（首页页脚）

根据本平台数据来源规范，在首页最底部页脚固定展示合规声明与致谢信息：
- **核心书目数据集**：感谢 GitHub 开源项目 `zhanyao/bqgmz-catalog` 提供公有领域书目元数据；
- **上游文献来源**：殆知阁（daizhige-org）、文硕阁、chinese-poetry（公有领域）及 scripta-sinica（遵循 **CC BY-SA 4.0** 协议署名共享）；
- **平台边界声明**：本站仅展示书目元数据与个人阅读进度，不托管任何受版权保护的正文内容，原书阅读均通过合规外链跳转至公开阅读页。
