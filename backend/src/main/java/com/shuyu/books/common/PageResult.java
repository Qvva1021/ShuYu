package com.shuyu.books.common;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 通用分页结果封装。
 *
 * @param <T> 列表记录类型
 */
@Data // 自动生成 get/set、toString 等方法
@NoArgsConstructor // 自动生成无参构造器
@AllArgsConstructor // 自动生成全参构造器（替代手写 4 个参数的构造方法）
@Schema(description = "分页响应数据")
public class PageResult<T> {

    @Schema(description = "当前页数据列表")
    private List<T> records;

    @Schema(description = "总记录数", example = "4373")
    private long total;

    @Schema(description = "当前页码（从 1 开始）", example = "1")
    private int page;

    @Schema(description = "每页条数", example = "10")
    private int size;
}
