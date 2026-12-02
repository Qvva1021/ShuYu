package com.shuyu.books.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 更新书架阅读状态与章节进度请求参数（DTO 层）。
 */
@Data
@Schema(description = "更新书架阅读进度请求参数")
public class BookshelfUpdateDTO {

    @NotNull(message = "用户 ID 不能为空")
    @Schema(description = "当前登录用户的 ID", example = "2")
    private Long userId;

    @Schema(description = "阅读状态：WANT（想读）/ READING（在读）/ FINISHED（已读）", example = "READING")
    private String readStatus;

    @Schema(description = "当前已读章节数", example = "30")
    private Integer currentChapter;
}
