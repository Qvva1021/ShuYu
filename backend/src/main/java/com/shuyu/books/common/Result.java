package com.shuyu.books.common;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 统一 REST 接口响应封装。
 * 所有后端接口都统一返回这个格式，方便前端按相同规则解析数据。
 *
 * @param <T> 响应数据 data 的具体类型
 */
@Data // Lombok 注解：自动生成 get/set、toString 等方法，不用自己手写
@NoArgsConstructor // Lombok 注解：自动生成无参构造器
@Schema(description = "统一接口响应体")
public class Result<T> {

    @Schema(description = "业务状态码，200 表示成功", example = "200")
    private int code;

    @Schema(description = "提示消息", example = "success")
    private String message;

    @Schema(description = "响应数据")
    private T data;

    @Schema(description = "响应时间")
    private LocalDateTime timestamp;

    private Result(int code, String message, T data) {
        this.code = code;
        this.message = message;
        this.data = data;
        this.timestamp = LocalDateTime.now();
    }

    /**
     * 成功返回（带数据，默认提示 success）。
     */
    public static <T> Result<T> ok(T data) {
        return new Result<>(200, "success", data);
    }

    /**
     * 成功返回（自定义提示消息和数据）。
     */
    public static <T> Result<T> ok(String message, T data) {
        return new Result<>(200, message, data);
    }

    /**
     * 失败返回（携带错误状态码和错误提示）。
     */
    public static <T> Result<T> fail(int code, String message) {
        return new Result<>(code, message, null);
    }
}
