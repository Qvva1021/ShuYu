package com.shuyu.books.common;

import lombok.Getter;

/**
 * 可控业务异常：在 Service 中遇到业务规则不满足时主动抛出，
 * 会被 GlobalExceptionHandler 统一捕获并转成前端能看懂的 JSON 错误提示。
 */
@Getter // Lombok 注解：自动生成 getCode() 方法
public class BusinessException extends RuntimeException {

    /**
     * 业务状态码（如 400 参数错误、403 无权限、404 资源不存在）
     */
    private final int code;

    public BusinessException(int code, String message) {
        super(message);
        this.code = code;
    }

    public BusinessException(String message) {
        this(400, message);
    }
}
