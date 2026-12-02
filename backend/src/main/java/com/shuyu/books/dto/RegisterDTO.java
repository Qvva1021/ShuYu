package com.shuyu.books.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 用户注册请求参数（DTO 层：只接收前端注册表单需要的字段）。
 */
@Data
@Schema(description = "读者注册请求参数")
public class RegisterDTO {

    @NotBlank(message = "用户名不能为空")
    @Schema(description = "登录账号（唯一）", example = "zhangsan")
    private String username;

    @NotBlank(message = "密码不能为空")
    @Schema(description = "登录密码", example = "123456")
    private String password;

    @Schema(description = "用户昵称（不填则默认与用户名相同）", example = "书海漫游者")
    private String nickname;
}
