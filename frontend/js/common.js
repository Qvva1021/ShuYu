/**
 * ============================================================================
 * 「书屿」全站公共脚本（common.js）
 * 功能说明：
 * 1. 自动识别并切换日间/夜间主题（存在 localStorage 里，换页面不丢失）
 * 2. 统一封装后端接口请求 apiRequest()（使用浏览器原生的 fetch）
 * 3. 统一渲染顶部导航栏和底部数据源致谢页脚
 * 4. 提供公共的“加入书架”、“打开图书详情弹窗”、“提示框”方法
 * ============================================================================
 */

// 1. 自适应接口地址：
// 如果当前是在本地直接打开 HTML 文件或使用 IDE 预览端口，就请求 http://localhost:8080/api；
// 如果以后部署到 80 端口同源环境，自动走相对路径 /api
const API_BASE = (location.protocol === "file:" || (location.port && location.port !== "80"))
  ? "http://localhost:8080/api"
  : "/api";

// 2. 页面一加载就先应用上次记住的日间/夜间主题，防止界面闪烁
(function applySavedThemeImmediately() {
  const savedTheme = localStorage.getItem("shuyu_theme") || "light";
  document.documentElement.setAttribute("data-theme", savedTheme);
})();

/**
 * 读取当前登录的用户信息（如果没登录返回 null）。
 * @returns {{id:number, username:string, nickname:string, role:string}|null}
 */
function getCurrentUser() {
  const raw = localStorage.getItem("shuyu_user");
  if (!raw) return null;
  try {
    return JSON.parse(raw);
  } catch (e) {
    localStorage.removeItem("shuyu_user");
    return null;
  }
}

/**
 * 保存登录用户信息到浏览器本地存储。
 */
function saveCurrentUser(user) {
  localStorage.setItem("shuyu_user", JSON.stringify(user));
}

/**
 * 退出登录：清除本地缓存的用户信息。
 */
function logoutUser() {
  localStorage.removeItem("shuyu_user");
  showToast("已退出当前账号");
  setTimeout(() => {
    window.location.href = "index.html";
  }, 500);
}

/**
 * 统一后端 REST 接口请求工具。
 * @param {string} path 例如 "/books/rankings?limit=5"
 * @param {object} options fetch 配置（method、body 等）
 * @returns {Promise<any>} 直接返回后端 Result.data 里的数据
 */
async function apiRequest(path, options = {}) {
  const headers = {
    "Content-Type": "application/json",
    ...(options.headers || {})
  };

  let response;
  try {
    response = await fetch(API_BASE + path, {
      ...options,
      headers
    });
  } catch (networkErr) {
    throw new Error("无法连接后端服务，请确认 Spring Boot 已在 8080 端口启动");
  }

  let result;
  try {
    result = await response.json();
  } catch (parseErr) {
    throw new Error("后端返回数据格式异常（HTTP " + response.status + "）");
  }

  // 后端统一返回 { code: 200, message: "...", data: ... }
  if (!response.ok || result.code !== 200) {
    throw new Error(result.message || "请求失败");
  }
  return result.data;
}

/**
 * 防止把书名或作者里的特殊符号当成 HTML 解析（基础安全转义）。
 */
function escapeHtml(value) {
  if (value === null || value === undefined) return "";
  return String(value)
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;")
    .replace(/'/g, "&#39;");
}

/**
 * 校验外链是否以 http:// 或 https:// 开头，避免非法链接。
 */
function safeHttpUrl(url) {
  if (!url || typeof url !== "string") return "";
  const trimmed = url.trim();
  if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
    return trimmed;
  }
  return "";
}

/**
 * 在页面顶部弹出一条古风浮动提示消息。
 */
function showToast(message, isError = false) {
  let toast = document.getElementById("shuyu-toast");
  if (!toast) {
    toast = document.createElement("div");
    toast.id = "shuyu-toast";
    toast.className = "toast-msg";
    document.body.appendChild(toast);
  }
  toast.textContent = message;
  toast.className = "toast-msg show" + (isError ? " error" : "");
  clearTimeout(window._shuyuToastTimer);
  window._shuyuToastTimer = setTimeout(() => {
    toast.classList.remove("show");
  }, 2600);
}

/**
 * 切换日间/夜间模式，并把选择保存到 localStorage。
 */
function toggleTheme() {
  const current = document.documentElement.getAttribute("data-theme") || "light";
  const next = current === "dark" ? "light" : "dark";
  document.documentElement.setAttribute("data-theme", next);
  localStorage.setItem("shuyu_theme", next);
  updateThemeButtonLabel();
}

function updateThemeButtonLabel() {
  const btn = document.getElementById("header-theme-btn");
  if (!btn) return;
  const isDark = document.documentElement.getAttribute("data-theme") === "dark";
  btn.textContent = isDark ? "☀ 日间宣纸" : "🌙 莫高夜读";
}

/**
 * 渲染全站统一的加厚檀木顶部导航栏（含艺术古卷 Logo 与放大楷体「书屿」）。
 * @param {string} activePage 当前页面标识："index" | "search" | "ranking" | "bookshelf" | "login" | "admin"
 */
function renderHeader(activePage) {
  const headerEl = document.getElementById("site-header");
  if (!headerEl) return;

  const user = getCurrentUser();
  const isAdmin = user && user.role === "ADMIN";

  // 只有在非首页、非检索页、非管理后台时在顶栏附带迷你检索框，保持顶栏单行整洁
  const showMiniSearch = activePage !== "index" && activePage !== "search" && activePage !== "admin";

  headerEl.className = "site-header";
  headerEl.innerHTML = `
    <div class="header-inner">
      <a href="index.html" class="brand-link" title="返回书屿首页">
        <!-- 定制艺术图书山屿 SVG Logo -->
        <svg class="brand-logo" viewBox="0 0 48 48" fill="none" aria-hidden="true">
          <rect x="2" y="2" width="44" height="44" rx="9" stroke="#C9973E" stroke-width="1.6" fill="rgba(201,151,62,0.14)"/>
          <path d="M9 33 C14 30, 19 30, 24 33 C29 30, 34 30, 39 33 L39 17 C34 14, 29 14, 24 17 C19 14, 14 14, 9 17 Z"
                fill="#F7F2E7" fill-opacity="0.16" stroke="#DFB15B" stroke-width="1.6" stroke-linejoin="round"/>
          <line x1="24" y1="17" x2="24" y2="33" stroke="#DFB15B" stroke-width="1.3"/>
          <path d="M12 28 L18 22 L23 26 L29 20 L36 28" stroke="#E8C87A" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round"/>
          <circle cx="32" cy="14" r="3.2" fill="#B83B2A" stroke="#F7F2E7" stroke-width="0.9"/>
        </svg>
        <div class="brand-text-wrap">
          <div class="brand-title-row">
            <span class="brand-name">书 屿</span>
            <span class="brand-seal">印</span>
          </div>
          <span class="brand-sub">中国古籍数字藏书阁</span>
        </div>
      </a>

      ${showMiniSearch ? `
        <form class="header-mini-search" onsubmit="return submitMiniSearch(event)">
          <input id="mini-search-input" type="text" placeholder="搜书名 / 作者..." />
          <button type="submit">检索</button>
        </form>
      ` : ""}

      <nav class="nav-links">
        <a href="index.html" class="nav-item ${activePage === "index" ? "active" : ""}">首页</a>
        <a href="search.html" class="nav-item ${activePage === "search" ? "active" : ""}">典籍检索</a>
        <a href="ranking.html" class="nav-item ${activePage === "ranking" ? "active" : ""}">排行榜</a>
        <a href="bookshelf.html" class="nav-item ${activePage === "bookshelf" ? "active" : ""}">我的书架</a>
        ${isAdmin ? `<a href="admin.html" class="nav-item ${activePage === "admin" ? "active" : ""}">管理后台</a>` : ""}

        ${user ? `
          <span class="nav-user-badge">${escapeHtml(user.nickname || user.username)}（${isAdmin ? "管理员" : "读者"}）</span>
          <button type="button" class="nav-btn" onclick="logoutUser()">退出</button>
        ` : `
          <a href="login.html" class="nav-btn">登录 / 注册</a>
        `}

        <button type="button" id="header-theme-btn" class="theme-toggle-btn" onclick="toggleTheme()"></button>
      </nav>
    </div>
  `;

  updateThemeButtonLabel();
}

function submitMiniSearch(event) {
  event.preventDefault();
  const input = document.getElementById("mini-search-input");
  const kw = input ? input.value.trim() : "";
  window.location.href = kw ? ("search.html?keyword=" + encodeURIComponent(kw)) : "search.html";
  return false;
}

/**
 * 渲染首页底部数据源合规致谢页脚。
 */
function renderFooter() {
  const footerEl = document.getElementById("site-footer");
  if (!footerEl) return;

  footerEl.className = "site-footer";
  footerEl.innerHTML = `
    <div class="footer-inner">
      <div>
        <strong>「书屿」中文经典文学目录与阅读书架平台</strong> · 仅存储并展示公开书目元数据，点击阅读均跳转至原始公版文献页。
      </div>
      <div>
        特别致谢开源书目数据源：
        <a href="https://github.com/zhanyao/bqgmz-catalog" target="_blank" rel="noopener noreferrer">zhanyao/bqgmz-catalog</a>
        （汇集殆知阁 daizhige-org、文硕阁、chinese-poetry、Project Gutenberg 公有领域文献，以及遵循
        <strong>CC BY-SA 4.0</strong> 署名共享协议的 scripta-sinica）。
      </div>
    </div>
  `;
}

/**
 * 公共方法：点击“加入书架”按钮时调用。
 * 未登录会提示并跳转到登录页；已登录则调用后端 POST /api/bookshelf。
 */
async function addBookToBookshelf(bookId, buttonEl) {
  const user = getCurrentUser();
  if (!user) {
    showToast("请先登录后再将典籍加入个人书架", true);
    setTimeout(() => {
      window.location.href = "login.html?redirect=" + encodeURIComponent(window.location.href);
    }, 700);
    return;
  }

  if (buttonEl) {
    buttonEl.disabled = true;
    buttonEl.textContent = "加入中...";
  }

  try {
    await apiRequest("/bookshelf", {
      method: "POST",
      body: JSON.stringify({
        userId: user.id,
        bookId: bookId
      })
    });
    showToast("已加入个人书架");
    if (buttonEl) {
      buttonEl.textContent = "已在书架 ✓";
    }
  } catch (err) {
    showToast(err.message, true);
    if (buttonEl) {
      buttonEl.disabled = false;
      buttonEl.textContent = "+ 加入书架";
    }
  }
}

/**
 * 公共方法：打开图书详情弹窗（严格展示 11 个规范化书目字段）。
 */
async function openBookDetailModal(bookId) {
  let mask = document.getElementById("book-detail-modal");
  if (!mask) {
    mask = document.createElement("div");
    mask.id = "book-detail-modal";
    mask.className = "modal-mask";
    mask.innerHTML = `
      <div class="modal-box" onclick="event.stopPropagation()">
        <div class="modal-header">
          <h3 class="modal-title" id="modal-book-title">典籍详情</h3>
          <button type="button" class="modal-close" onclick="closeBookDetailModal()">×</button>
        </div>
        <div id="modal-book-body">正在读取典籍元数据...</div>
      </div>
    `;
    mask.addEventListener("click", closeBookDetailModal);
    document.body.appendChild(mask);
  }

  mask.classList.add("open");
  const bodyEl = document.getElementById("modal-book-body");
  bodyEl.innerHTML = "<p>正在加载典籍详情...</p>";

  try {
    const book = await apiRequest("/books/" + bookId);
    document.getElementById("modal-book-title").textContent = "《" + (book.title || "未知书名") + "》";
    const readHref = safeHttpUrl(book.sourceUrl);
    bodyEl.innerHTML = `
      <div class="meta-grid">
        <div class="meta-item"><span>书名：</span><strong>${escapeHtml(book.title)}</strong></div>
        <div class="meta-item"><span>拼音首字母：</span><span class="badge-gold">${escapeHtml(book.titleInitial || "#")}</span></div>
        <div class="meta-item"><span>作者：</span>${escapeHtml(book.author)}</div>
        <div class="meta-item"><span>朝代：</span>${escapeHtml(book.dynasty)}</div>
        <div class="meta-item"><span>语种：</span>${escapeHtml(book.language)}</div>
        <div class="meta-item"><span>国家/地区：</span>${escapeHtml(book.country)}</div>
        <div class="meta-item"><span>章节单位：</span>${escapeHtml(book.chapterUnit)}</div>
        <div class="meta-item"><span>总章节数：</span>${book.chapterCount ?? 0} ${escapeHtml(book.chapterUnit || "")}</div>
        <div class="meta-item"><span>总字数：</span>${Number(book.wordCount || 0).toLocaleString()} 字</div>
        <div class="meta-item"><span>书架热度：</span>${book.shelfCount ?? 0} 人收藏</div>
        <div class="meta-item" style="grid-column: 1 / -1;"><span>来源库：</span>${escapeHtml(book.sourceSite || "公版书目")}</div>
        <div class="meta-item" style="grid-column: 1 / -1;"><span>数据源编号：</span>${escapeHtml(book.sourceUid)}</div>
      </div>
      <div style="display:flex; gap:10px; justify-content:flex-end; margin-top:16px; flex-wrap:wrap;">
        ${readHref ? `<a class="btn btn-outline" href="${escapeHtml(readHref)}" target="_blank" rel="noopener noreferrer">前往原站阅读 ↗</a>` : ""}
        <button type="button" class="btn btn-seal" onclick="addBookToBookshelf(${book.id}, this)">+ 加入个人书架</button>
      </div>
    `;
  } catch (err) {
    bodyEl.innerHTML = `<p style="color:var(--seal);">${escapeHtml(err.message)}</p>`;
  }
}

function closeBookDetailModal() {
  const mask = document.getElementById("book-detail-modal");
  if (mask) {
    mask.classList.remove("open");
  }
}

/**
 * 渲染通用分页条（含 上一页 / 当前页 / 下一页 / 输入页码跳转）。
 * @param {HTMLElement} container 分页容器元素
 * @param {number} currentPage 当前页码
 * @param {number} totalPages 总页数
 * @param {function(number):void} onPageChange 切换页码时调用的函数
 */
function renderPageJumpBar(container, currentPage, totalPages, onPageChange) {
  if (!container) return;
  container.innerHTML = "";
  container.style.display = "flex";
  container.style.alignItems = "center";
  container.style.justifyContent = "center";
  container.style.gap = "10px";
  container.style.flexWrap = "wrap";

  const prevBtn = document.createElement("button");
  prevBtn.type = "button";
  prevBtn.className = "btn btn-sm btn-ghost";
  prevBtn.textContent = "← 上一页";
  prevBtn.disabled = currentPage <= 1;
  prevBtn.onclick = () => onPageChange(currentPage - 1);

  const infoSpan = document.createElement("span");
  infoSpan.style.fontSize = "14px";
  infoSpan.innerHTML = `第 <strong>${currentPage}</strong> / ${totalPages} 页`;

  const nextBtn = document.createElement("button");
  nextBtn.type = "button";
  nextBtn.className = "btn btn-sm btn-ghost";
  nextBtn.textContent = "下一页 →";
  nextBtn.disabled = currentPage >= totalPages;
  nextBtn.onclick = () => onPageChange(currentPage + 1);

  const jumpForm = document.createElement("form");
  jumpForm.style.display = "inline-flex";
  jumpForm.style.alignItems = "center";
  jumpForm.style.gap = "6px";
  jumpForm.innerHTML = `
    <span style="font-size:13px; color:var(--text-muted);">跳至第</span>
    <input type="number" min="1" max="${totalPages}" value="${currentPage}" class="input"
           style="width:78px; padding:5px 8px; text-align:center;" aria-label="输入目标页码" />
    <span style="font-size:13px; color:var(--text-muted);">页</span>
    <button type="submit" class="btn btn-sm btn-primary">跳转</button>
  `;
  jumpForm.onsubmit = (e) => {
    e.preventDefault();
    const input = jumpForm.querySelector("input");
    const raw = parseInt(input.value || "1", 10);
    if (isNaN(raw)) return false;
    // 把输入页码限制在 1 ~ totalPages 之间，避免越界
    const target = Math.min(totalPages, Math.max(1, raw));
    onPageChange(target);
    return false;
  };

  container.append(prevBtn, infoSpan, nextBtn, jumpForm);
}
