package com.shuyu.books.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 加入个人书架请求参数（DTO 层）。
 */
@Data
@Schema(description = "加入书架请求参数")
public class BookshelfAddDTO {

    @NotNull(message = "用户 ID 不能为空")
    @Schema(description = "当前登录用户的 ID", example = "2")
    private Long userId;

    @NotNull(message = "图书 ID 不能为空")
    @Schema(description = "要加入书架的图书 ID", example = "135")
    private Long bookId;
}
