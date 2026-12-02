package com.shuyu.books.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 系统用户实体类（Entity 层：映射数据库 sys_user 表）。
 */
@Data // Lombok 自动生成 get/set 等方法
@NoArgsConstructor
@AllArgsConstructor
@TableName("sys_user") // 对应数据库 sys_user 表
public class SysUser {

    /**
     * 用户主键 ID（数据库自增）
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 登录账号（唯一）
     */
    private String username;

    /**
     * 登录密码（本阶段先存明文，后续再替换为加密密文）
     */
    private String passwordHash;

    /**
     * 用户昵称
     */
    private String nickname;

    /**
     * 角色：USER（普通读者）/ ADMIN（管理员）
     */
    private String role;

    /**
     * 账号状态：1 正常 / 0 禁用
     */
    private Integer status;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
