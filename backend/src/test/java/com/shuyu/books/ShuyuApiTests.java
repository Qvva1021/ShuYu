package com.shuyu.books;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 后端 Controller 接口功能测试（MockMvc + @SpringBootTest + @Transactional）。
 * 特点：完整走通 HTTP 请求参数校验 -> Controller -> Service -> MyBatis-Plus -> MySQL 全链路，
 *       每个测试方法结束后自动回滚事务，不污染线上/演示数据库数据。
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ShuyuApiTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    /**
     * 接口测试 1：用户注册与登录（含入参校验 @Valid 与身份不匹配 403 拦截）。
     */
    @Test
    void registerAndLoginRoleVerificationApiFlow() throws Exception {
        // 1. 注册新读者账号
        String registerBody = objectMapper.writeValueAsString(Map.of(
                "username", "test_reader_api",
                "password", "123456",
                "nickname", "接口测试读者"
        ));

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.username").value("test_reader_api"))
                .andExpect(jsonPath("$.data.role").value("USER"))
                .andExpect(jsonPath("$.data.passwordHash").doesNotExist());

        // 2. 新用户选择 USER 身份登录成功
        String readerLoginBody = objectMapper.writeValueAsString(Map.of(
                "username", "test_reader_api",
                "password", "123456",
                "loginRole", "USER"
        ));
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(readerLoginBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.nickname").value("接口测试读者"));

        // 3. 管理员账号 admin 误用 USER 入口登录 -> 业务状态码 403
        String mismatchLoginBody = objectMapper.writeValueAsString(Map.of(
                "username", "admin",
                "password", "123456",
                "loginRole", "USER"
        ));
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mismatchLoginBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(403));

        // 4. 空密码触发 @NotBlank 参数校验 -> 业务状态码 400
        String invalidLoginBody = objectMapper.writeValueAsString(Map.of(
                "username", "admin",
                "password", "",
                "loginRole", "ADMIN"
        ));
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidLoginBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(400));
    }

    /**
     * 接口测试 2：多维排行榜、朝代统计与图书详情查询接口。
     */
    @Test
    void rankingsAndBookDetailApiWorks() throws Exception {
        // 1. 书架热度榜前 10 名（第 1 名应为热度最高的《红楼梦》）
        mockMvc.perform(get("/api/books/rankings")
                        .param("type", "shelf")
                        .param("limit", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data", hasSize(10)))
                .andExpect(jsonPath("$.data[0].title").value("红楼梦"));

        // 2. 浩瀚字数榜 + 朝代过滤（清朝前 5 名）
        mockMvc.perform(get("/api/books/rankings")
                        .param("type", "words")
                        .param("dynasty", "清")
                        .param("limit", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data", hasSize(5)))
                .andExpect(jsonPath("$.data[0].dynasty").value("清"));

        // 3. 朝代统计与单本图书详情（存在 vs 不存在）
        mockMvc.perform(get("/api/books/dynasties"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data[0].dynasty").exists());

        mockMvc.perform(get("/api/books/135"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.title").value("红楼梦"));

        mockMvc.perform(get("/api/books/9999999"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(404));
    }

    /**
     * 接口测试 3：个人书架全链路（加入 -> 更新进度 -> 切回想读并保留进度 -> 筛选查询 -> 移出）。
     */
    @Test
    void bookshelfFullLifecycleApiFlow() throws Exception {
        // 先创建一个独立测试读者账号，拿到 userId，避免受现有演示账号数据影响
        String regBody = objectMapper.writeValueAsString(Map.of(
                "username", "shelf_flow_tester",
                "password", "123456"
        ));
        MvcResult regResult = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(regBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andReturn();

        JsonNode regJson = objectMapper.readTree(regResult.getResponse().getContentAsString());
        long userId = regJson.path("data").path("id").asLong();

        // 1. 加入《红楼梦》（id = 135）到书架 -> 默认 WANT、0%
        String addBody = objectMapper.writeValueAsString(Map.of(
                "userId", userId,
                "bookId", 135L
        ));
        mockMvc.perform(post("/api/bookshelf")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(addBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.readStatus").value("WANT"))
                .andExpect(jsonPath("$.data.currentChapter").value(0));

        // 2. 更新为在读 20 回 -> 20 / 120 = 16.67%
        String readingBody = objectMapper.writeValueAsString(Map.of(
                "userId", userId,
                "readStatus", "READING",
                "currentChapter", 20
        ));
        mockMvc.perform(put("/api/bookshelf/135")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(readingBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.readStatus").value("READING"))
                .andExpect(jsonPath("$.data.currentChapter").value(20))
                .andExpect(jsonPath("$.data.progressPercent").value(16.67));

        // 3. 切换状态回“想读 WANT”同时保留原章节进度 20 回 -> 进度仍为 16.67%
        String wantBody = objectMapper.writeValueAsString(Map.of(
                "userId", userId,
                "readStatus", "WANT",
                "currentChapter", 20
        ));
        mockMvc.perform(put("/api/bookshelf/135")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(wantBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.readStatus").value("WANT"))
                .andExpect(jsonPath("$.data.currentChapter").value(20))
                .andExpect(jsonPath("$.data.progressPercent").value(16.67));

        // 4. 按状态 WANT 查询书架列表，确认书已在 WANT 列表中
        mockMvc.perform(get("/api/bookshelf")
                        .param("userId", String.valueOf(userId))
                        .param("readStatus", "WANT"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data", hasSize(1)))
                .andExpect(jsonPath("$.data[0].bookId").value(135));

        // 5. 移出书架并确认列表清空
        mockMvc.perform(delete("/api/bookshelf/135")
                        .param("userId", String.valueOf(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        mockMvc.perform(get("/api/bookshelf")
                        .param("userId", String.valueOf(userId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(0)));
    }

    /**
     * 接口测试 4：管理员新增、修改与逻辑下架图书全链路验证。
     */
    @Test
    void adminBookCreateUpdateAndOffShelfApiFlow() throws Exception {
        // 1. 新增一本测试图书
        String createBody = objectMapper.writeValueAsString(Map.of(
                "title", "菜根谭（测试版）",
                "titleInitial", "C",
                "author", "洪应明",
                "dynasty", "明",
                "chapterUnit", "章",
                "chapterCount", 20,
                "wordCount", 15000,
                "sourceSite", "接口测试录入"
        ));
        MvcResult createResult = mockMvc.perform(post("/api/admin/books")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.status").value(1))
                .andReturn();

        JsonNode createJson = objectMapper.readTree(createResult.getResponse().getContentAsString());
        long createdId = createJson.path("data").path("id").asLong();

        // 2. 修改书名与章节数
        String updateBody = objectMapper.writeValueAsString(Map.of(
                "title", "菜根谭（修订版）",
                "titleInitial", "C",
                "author", "洪应明",
                "dynasty", "明",
                "chapterUnit", "卷",
                "chapterCount", 2,
                "wordCount", 15200
        ));
        mockMvc.perform(put("/api/admin/books/" + createdId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.title").value("菜根谭（修订版）"));

        // 3. 详情接口可见新修改后的书名
        mockMvc.perform(get("/api/books/" + createdId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.title").value("菜根谭（修订版）"));

        // 4. 逻辑下架后，前台详情接口查不到（返回业务码 404）
        mockMvc.perform(delete("/api/admin/books/" + createdId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        mockMvc.perform(get("/api/books/" + createdId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(404));
    }
}
