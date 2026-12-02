package com.shuyu.books.controller;

import com.shuyu.books.common.Result;
import com.shuyu.books.dto.AdminBookSaveDTO;
import com.shuyu.books.entity.Book;
import com.shuyu.books.service.AdminBookService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理员图书管理控制器（Controller 层）。
 * 列表查询直接复用 GET /api/books 接口，这里只负责新增、修改和下架。
 */
@Tag(name = "05. 管理员图书管理", description = "提供图书新增、修改、下架管理接口")
@RestController
@RequestMapping("/api/admin/books") // 统一接口前缀：/api/admin/books
public class AdminBookController {

    @Autowired
    private AdminBookService adminBookService;

    @Operation(summary = "新增经典图书", description = "管理员录入新书，后端自动生成编号与唯一指纹")
    @PostMapping // 完整路径：POST /api/admin/books
    public Result<Book> createBook(@Valid @RequestBody AdminBookSaveDTO saveDTO) {
        return Result.ok("新增图书成功", adminBookService.createBook(saveDTO));
    }

    @Operation(summary = "修改图书信息", description = "根据图书 ID 修改书名、作者、朝代、章节数等基本字段")
    @PutMapping("/{id}") // 完整路径：PUT /api/admin/books/{id}
    public Result<Book> updateBook(
            @Parameter(description = "图书主键 ID", example = "135") @PathVariable Long id,
            @Valid @RequestBody AdminBookSaveDTO saveDTO) {
        return Result.ok("修改图书成功", adminBookService.updateBook(id, saveDTO));
    }

    @Operation(summary = "下架图书", description = "将图书状态 status 改为 0（逻辑下架），不影响历史书架关联")
    @DeleteMapping("/{id}") // 完整路径：DELETE /api/admin/books/{id}
    public Result<Void> offShelfBook(@Parameter(description = "图书主键 ID", example = "135") @PathVariable Long id) {
        adminBookService.offShelfBook(id);
        return Result.ok("图书已下架", null);
    }
}
