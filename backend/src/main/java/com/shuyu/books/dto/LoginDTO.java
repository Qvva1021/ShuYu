package com.shuyu.books.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 用户登录请求参数（DTO 层：接收登录表单数据）。
 */
@Data
@Schema(description = "用户登录请求参数")
public class LoginDTO {

    @NotBlank(message = "用户名不能为空")
    @Schema(description = "登录账号", example = "reader")
    private String username;

    @NotBlank(message = "密码不能为空")
    @Schema(description = "登录密码", example = "123456")
    private String password;

    @Schema(description = "前端选择的登录身份：USER（普通读者）/ ADMIN（管理员）", example = "USER")
    private String loginRole = "USER";
}
