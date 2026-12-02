package com.shuyu.books;

import com.shuyu.books.dto.BookQueryDTO;
import com.shuyu.books.service.BookService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 阶段三骨架工程集成冒烟测试：验证 Spring 上下文、MyBatis 数据库连通性、示例检索接口及 OpenAPI 文档端点。
 */
@SpringBootTest
@AutoConfigureMockMvc
class ShuyuApplicationTests {

    @Autowired
    private BookService bookService;

    @Autowired
    private MockMvc mockMvc;

    @Test
    void contextLoadsAndDatabaseConnected() {
        long count = bookService.countActiveBooks();
        assertTrue(count >= 2000, "入库图书数应不少于 2000 条，当前：" + count);
    }

    @Test
    void healthEndpointReturnsUpAndBookCount() throws Exception {
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.status").value("UP"))
                .andExpect(jsonPath("$.data.database").value("shuyu_books"));
    }

    @Test
    void searchBooksByInitialSortWorks() {
        BookQueryDTO query = new BookQueryDTO();
        query.setTitle("红楼梦");
        query.setSortBy("initial");
        query.setOrder("asc");
        query.setSize(20);
        var page = bookService.searchBooks(query);
        assertTrue(page.getTotal() >= 1);

        // 验证结果确实按拼音首字母升序排列，且包含《红楼梦》(H)
        String prevInitial = "";
        boolean foundExact = false;
        for (var book : page.getRecords()) {
            assertTrue(book.getTitle().contains("红楼梦"));
            assertTrue(prevInitial.compareTo(book.getTitleInitial()) <= 0,
                    "首字母应升序排列，但 " + prevInitial + " 出现在 " + book.getTitleInitial() + " 之前");
            prevInitial = book.getTitleInitial();
            if ("红楼梦".equals(book.getTitle()) && "H".equals(book.getTitleInitial())) {
                foundExact = true;
            }
        }
        assertTrue(foundExact, "检索结果应包含《红楼梦》且首字母为 H");
    }

    @Test
    void openApiAndSwaggerUiAreAccessible() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.openapi").exists())
                .andExpect(jsonPath("$.paths['/api/health']").exists())
                .andExpect(jsonPath("$.paths['/api/books']").exists());

        mockMvc.perform(get("/swagger-ui/index.html"))
                .andExpect(status().isOk());
    }
}
