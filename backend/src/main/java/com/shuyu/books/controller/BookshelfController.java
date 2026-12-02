package com.shuyu.books.controller;

import com.shuyu.books.common.Result;
import com.shuyu.books.dto.BookshelfAddDTO;
import com.shuyu.books.dto.BookshelfUpdateDTO;
import com.shuyu.books.service.BookshelfService;
import com.shuyu.books.vo.BookshelfVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 个人书架与阅读进度控制器（Controller 层）。
 */
@Tag(name = "04. 个人书架与进度", description = "提供查询个人书架、加入书架、更新章节进度、移出书架接口")
@RestController
@RequestMapping("/api/bookshelf") // 统一接口前缀：/api/bookshelf
public class BookshelfController {

    @Autowired
    private BookshelfService bookshelfService;

    @Operation(summary = "查询个人书架列表", description = "根据用户 ID 查询书架上的图书与阅读进度，支持按状态过滤")
    @GetMapping // 完整路径：GET /api/bookshelf
    public Result<List<BookshelfVO>> listMyBookshelf(
            @Parameter(description = "当前登录用户 ID", example = "2")
            @RequestParam Long userId,
            @Parameter(description = "可选状态过滤：WANT / READING / FINISHED", example = "READING")
            @RequestParam(required = false) String readStatus) {
        return Result.ok(bookshelfService.listMyBookshelf(userId, readStatus));
    }

    @Operation(summary = "加入个人书架", description = "收藏一本图书到个人书架，并自动增加图书热度")
    @PostMapping // 完整路径：POST /api/bookshelf
    public Result<BookshelfVO> addToBookshelf(@Valid @RequestBody BookshelfAddDTO addDTO) {
        return Result.ok("已加入书架", bookshelfService.addToBookshelf(addDTO));
    }

    @Operation(summary = "更新阅读状态与章节进度", description = "修改想读/在读/已读状态与当前章节数，后端自动算进度百分比")
    @PutMapping("/{bookId}") // 完整路径：PUT /api/bookshelf/{bookId}
    public Result<BookshelfVO> updateProgress(
            @Parameter(description = "图书 ID", example = "135") @PathVariable Long bookId,
            @Valid @RequestBody BookshelfUpdateDTO updateDTO) {
        return Result.ok("阅读进度已更新", bookshelfService.updateProgress(bookId, updateDTO));
    }

    @Operation(summary = "移出个人书架", description = "从个人书架中移除指定图书，并减少图书热度")
    @DeleteMapping("/{bookId}") // 完整路径：DELETE /api/bookshelf/{bookId}
    public Result<Void> removeFromBookshelf(
            @Parameter(description = "图书 ID", example = "135") @PathVariable Long bookId,
            @Parameter(description = "当前登录用户 ID", example = "2") @RequestParam Long userId) {
        bookshelfService.removeFromBookshelf(userId, bookId);
        return Result.ok("已移出书架", null);
    }
}
