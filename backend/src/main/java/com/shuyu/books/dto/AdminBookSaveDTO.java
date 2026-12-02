package com.shuyu.books.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 管理员新增或修改图书时提交的参数对象（DTO 层）。
 */
@Data
@Schema(description = "管理员保存图书参数")
public class AdminBookSaveDTO {

    @NotBlank(message = "书名不能为空")
    @Schema(description = "书名", example = "论语")
    private String title;

    @Schema(description = "书名拼音首字母（A-Z，不填则默认 #）", example = "L")
    private String titleInitial;

    @Schema(description = "书名全拼（可选）", example = "lunyu")
    private String titlePinyin;

    @NotBlank(message = "作者不能为空")
    @Schema(description = "作者", example = "孔子及其弟子")
    private String author;

    @NotBlank(message = "朝代不能为空")
    @Schema(description = "朝代", example = "春秋")
    private String dynasty;

    @Schema(description = "语种代码（默认 zh）", example = "zh")
    private String language = "zh";

    @Schema(description = "国家或地区（默认 中国）", example = "中国")
    private String country = "中国";

    @Schema(description = "章节单位（如：章/回/卷/篇）", example = "篇")
    private String chapterUnit = "章";

    @Schema(description = "总章节数", example = "20")
    private Integer chapterCount = 0;

    @Schema(description = "总字数", example = "15900")
    private Long wordCount = 0L;

    @Schema(description = "来源库说明", example = "手动录入")
    private String sourceSite = "管理员录入";

    @Schema(description = "原书外链 URL", example = "https://www.bqgmz.top/")
    private String sourceUrl = "";
}
