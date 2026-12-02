package com.shuyu.books.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 图书多条件检索参数对象（DTO 层：接收前端查询参数）。
 */
@Data // 自动生成所有属性的 get/set 等方法
@Schema(description = "图书检索查询参数")
public class BookQueryDTO {

    @Schema(description = "综合关键词（匹配书名或作者）", example = "红楼")
    private String keyword;

    @Schema(description = "书名模糊匹配", example = "三国演义")
    private String title;

    @Schema(description = "作者模糊匹配", example = "曹雪芹")
    private String author;

    @Schema(description = "朝代精确匹配", example = "清")
    private String dynasty;

    @Schema(description = "书名拼音首字母筛选（A-Z）", example = "H")
    private String initial;

    @Schema(description = "排序字段：initial（首字母）/ words（字数）/ chapters（章节数）/ shelf（热度）", example = "initial")
    private String sortBy = "shelf";

    @Schema(description = "排序方向：asc / desc", example = "desc")
    private String order = "desc";

    @Schema(description = "页码（从 1 开始）", example = "1")
    private int page = 1;

    @Schema(description = "每页条数（1~100）", example = "10")
    private int size = 10;

    /**
     * 计算 SQL 分页偏移量（例如第 2 页每页 10 条，偏移量就是 10）。
     */
    public int getOffset() {
        return Math.max(0, (Math.max(1, page) - 1) * clampSize());
    }

    /**
     * 把每页条数限制在 1~100 之间，防止前端传入过大数值拖慢数据库。
     */
    public int clampSize() {
        return Math.min(100, Math.max(1, size));
    }
}
