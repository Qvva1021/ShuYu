package com.shuyu.books.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 返回给前端的用户信息视图对象（VO 层：去掉了敏感的密码字段）。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "登录/注册返回的用户信息")
public class UserVO {

    @Schema(description = "用户主键 ID", example = "2")
    private Long id;

    @Schema(description = "登录账号", example = "reader")
    private String username;

    @Schema(description = "用户昵称", example = "书屿读者")
    private String nickname;

    @Schema(description = "角色：USER（普通读者）/ ADMIN（管理员）", example = "USER")
    private String role;
}
