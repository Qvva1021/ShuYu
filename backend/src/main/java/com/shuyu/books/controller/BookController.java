package com.shuyu.books.controller;

import com.shuyu.books.common.PageResult;
import com.shuyu.books.common.Result;
import com.shuyu.books.dto.BookQueryDTO;
import com.shuyu.books.entity.Book;
import com.shuyu.books.service.BookService;
import com.shuyu.books.vo.DynastyStatVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 经典图书检索与排行榜控制器（Controller 层）。
 */
@Tag(name = "02. 经典图书目录", description = "提供书名/作者/朝代/首字母检索排序、单本详情、朝代统计及多维排行榜")
@RestController
@RequestMapping("/api/books") // 本控制器下所有接口路径统一以 /api/books 开头
public class BookController {

    @Autowired
    private BookService bookService;

    @Operation(summary = "多维分页检索图书", description = "支持书名、作者、朝代、拼音首字母筛选及排序")
    @GetMapping // 完整路径：GET /api/books
    public Result<PageResult<Book>> searchBooks(@ParameterObject BookQueryDTO query) {
        return Result.ok(bookService.searchBooks(query));
    }

    @Operation(summary = "查询图书排行榜", description = "支持按 shelf(书架热度)、words(总字数)、chapters(章节数) 排行")
    @GetMapping("/rankings") // 完整路径：GET /api/books/rankings
    public Result<List<Book>> listRankings(
            @Parameter(description = "榜单类型：shelf / words / chapters", example = "shelf")
            @RequestParam(defaultValue = "shelf") String type,
            @Parameter(description = "可选朝代筛选", example = "清")
            @RequestParam(required = false) String dynasty,
            @Parameter(description = "返回前几条（1~50）", example = "10")
            @RequestParam(defaultValue = "10") Integer limit) {
        return Result.ok(bookService.listRankings(type, dynasty, limit));
    }

    @Operation(summary = "查询朝代分布统计", description = "返回已入库图书的朝代列表及各自藏书数量")
    @GetMapping("/dynasties") // 完整路径：GET /api/books/dynasties
    public Result<List<DynastyStatVO>> listDynasties() {
        return Result.ok(bookService.listDynastyStats());
    }

    @Operation(summary = "查询图书详情", description = "根据图书主键 ID 返回完整元数据与原书公开外链")
    @GetMapping("/{id}") // 完整路径：GET /api/books/{id}
    public Result<Book> getBookDetail(@Parameter(description = "图书主键 ID", example = "135") @PathVariable Long id) {
        return Result.ok(bookService.getBookById(id));
    }
}
