package com.shuyu.books.controller;

import com.shuyu.books.common.Result;
import com.shuyu.books.service.BookService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 系统健康检查控制器（Controller 层：负责接收前端请求并返回 JSON 结果）。
 */
@Tag(name = "01. 系统健康检查", description = "验证后端服务与 MySQL shuyu_books 数据库连通性")
@RestController // 告诉 Spring 这是一个控制器，并且把返回值直接转成 JSON 给前端
@RequestMapping("/api") // 统一接口前缀
public class HealthController {

    @Autowired // 从 Spring 容器中自动取出 BookService 对象
    private BookService bookService;

    @Operation(summary = "健康检查", description = "返回服务状态与数据库当前在架经典图书总量")
    @GetMapping("/health") // 完整访问路径：GET /api/health
    public Result<Map<String, Object>> health() {
        long activeBooks = bookService.countActiveBooks();
        return Result.ok(Map.of(
                "service", "shuyu-books",
                "status", "UP",
                "database", "shuyu_books",
                "activeBookCount", activeBooks
        ));
    }
}
