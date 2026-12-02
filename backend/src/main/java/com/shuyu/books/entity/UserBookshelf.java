package com.shuyu.books.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 个人书架与阅读进度实体类（Entity 层：映射数据库 user_bookshelf 表）。
 */
@Data // Lombok 自动生成 get/set 等方法
@NoArgsConstructor
@AllArgsConstructor
@TableName("user_bookshelf") // 对应数据库 user_bookshelf 表
public class UserBookshelf {

    /**
     * 书架记录主键 ID（数据库自增）
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 所属用户 ID（对应 sys_user.id）
     */
    private Long userId;

    /**
     * 收藏的图书 ID（对应 book.id）
     */
    private Long bookId;

    /**
     * 阅读状态：WANT（想读）/ READING（在读）/ FINISHED（已读）
     */
    private String readStatus;

    /**
     * 当前已读章节数
     */
    private Integer currentChapter;

    /**
     * 阅读进度百分比（0.00 ~ 100.00）
     */
    private BigDecimal progressPercent;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
