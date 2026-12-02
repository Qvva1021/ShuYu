package com.shuyu.books.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 个人书架列表展示视图对象（VO 层：把“书架进度信息”和“图书基本信息”拼在一起返回给前端）。
 */
@Data
@Schema(description = "个人书架展示项")
public class BookshelfVO {

    @Schema(description = "书架记录 ID")
    private Long id;

    @Schema(description = "用户 ID")
    private Long userId;

    @Schema(description = "图书 ID")
    private Long bookId;

    @Schema(description = "书名（来自 book 表）")
    private String title;

    @Schema(description = "作者（来自 book 表）")
    private String author;

    @Schema(description = "朝代（来自 book 表）")
    private String dynasty;

    @Schema(description = "章节单位（来自 book 表）")
    private String chapterUnit;

    @Schema(description = "总章节数（来自 book 表）")
    private Integer chapterCount;

    @Schema(description = "总字数（来自 book 表）")
    private Long wordCount;

    @Schema(description = "原书外链（来自 book 表）")
    private String sourceUrl;

    @Schema(description = "阅读状态：WANT（想读）/ READING（在读）/ FINISHED（已读）")
    private String readStatus;

    @Schema(description = "当前已读章节数")
    private Integer currentChapter;

    @Schema(description = "阅读进度百分比（0.00 ~ 100.00）")
    private BigDecimal progressPercent;

    @Schema(description = "最近更新时间")
    private LocalDateTime updatedAt;
}
