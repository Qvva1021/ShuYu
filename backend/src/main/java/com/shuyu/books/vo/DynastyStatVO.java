package com.shuyu.books.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 朝代分布统计视图对象（VO 层：专门用来给前端展示统计结果）。
 */
@Data
@Schema(description = "朝代藏书统计")
public class DynastyStatVO {

    @Schema(description = "朝代名称", example = "清")
    private String dynasty;

    @Schema(description = "该朝代上架图书数", example = "1704")
    private Long bookCount;
}
