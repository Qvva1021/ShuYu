-- 书屿（Shuyu）经典图书目录与个人书架平台 - 数据库建表脚本
-- MySQL 9.1.0 / utf8mb4_unicode_ci

CREATE DATABASE IF NOT EXISTS `shuyu_books`
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_unicode_ci;

USE `shuyu_books`;

-- 1. 用户表
CREATE TABLE IF NOT EXISTS `sys_user` (
  `id`            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '用户主键',
  `username`      VARCHAR(50)  NOT NULL COMMENT '登录账号（唯一）',
  `password_hash` VARCHAR(100) NOT NULL COMMENT '加密后的密码摘要',
  `nickname`      VARCHAR(50)  NOT NULL COMMENT '用户昵称',
  `role`          VARCHAR(20)  NOT NULL DEFAULT 'USER' COMMENT '角色：USER-普通读者 / ADMIN-管理员',
  `status`        TINYINT      NOT NULL DEFAULT 1 COMMENT '账号状态：1-正常 0-禁用',
  `created_at`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_sys_user_username` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='系统用户表';

-- 2. 经典图书主表（字段严格对齐 bqgmz-catalog 原始结构，并扩展清洗去重与拼音排序字段）
CREATE TABLE IF NOT EXISTS `book` (
  `id`            BIGINT        NOT NULL AUTO_INCREMENT COMMENT '图书主键',
  `source_uid`    VARCHAR(32)   NOT NULL COMMENT '数据源原始编号（12位十六进制）',
  `title`         VARCHAR(255)  NOT NULL COMMENT '书名',
  `title_initial` CHAR(1)       NOT NULL DEFAULT '#' COMMENT '书名拼音首字母（A-Z 或 #）',
  `title_pinyin`  VARCHAR(512)  NOT NULL DEFAULT '' COMMENT '书名全拼（首字母同组二级排序）',
  `author`        VARCHAR(150)  NOT NULL DEFAULT '佚名' COMMENT '作者',
  `dynasty`       VARCHAR(32)   NOT NULL DEFAULT '未知' COMMENT '朝代',
  `language`      VARCHAR(16)   NOT NULL DEFAULT 'zh' COMMENT '语种代码',
  `country`       VARCHAR(32)   NOT NULL DEFAULT '中国' COMMENT '国家或地区',
  `chapter_unit`  VARCHAR(16)   NOT NULL DEFAULT '章' COMMENT '章节单位（回/卷/篇/首/章）',
  `chapter_count` INT           NOT NULL DEFAULT 0 COMMENT '总章节数',
  `word_count`    BIGINT        NOT NULL DEFAULT 0 COMMENT '总字数',
  `source_site`   VARCHAR(128)  NOT NULL DEFAULT '' COMMENT '来源库（分号分隔）',
  `source_url`    VARCHAR(512)  NOT NULL DEFAULT '' COMMENT '公共领域原书阅读外链',
  `fingerprint`   CHAR(32)      NOT NULL COMMENT '清洗去重指纹（标准化书名+作者 MD5）',
  `shelf_count`   INT           NOT NULL DEFAULT 0 COMMENT '加入书架人数（排行榜热度）',
  `status`        TINYINT       NOT NULL DEFAULT 1 COMMENT '图书状态：1-上架 0-下架',
  `created_at`    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '入库时间',
  `updated_at`    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_book_source_uid` (`source_uid`),
  UNIQUE KEY `uk_book_fingerprint` (`fingerprint`),
  KEY `idx_book_title` (`title`),
  KEY `idx_book_author` (`author`),
  KEY `idx_book_dynasty` (`dynasty`),
  KEY `idx_book_initial` (`title_initial`, `title_pinyin`(100)),
  KEY `idx_book_rank_shelf` (`status`, `shelf_count` DESC, `word_count` DESC),
  KEY `idx_book_rank_words` (`status`, `word_count` DESC),
  KEY `idx_book_rank_chapters` (`status`, `chapter_count` DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='经典图书目录主表';

-- 3. 个人书架与阅读进度表
CREATE TABLE IF NOT EXISTS `user_bookshelf` (
  `id`               BIGINT       NOT NULL AUTO_INCREMENT COMMENT '书架记录主键',
  `user_id`          BIGINT       NOT NULL COMMENT '用户ID',
  `book_id`          BIGINT       NOT NULL COMMENT '图书ID',
  `read_status`      VARCHAR(20)  NOT NULL DEFAULT 'WANT' COMMENT '阅读状态：WANT-想读 / READING-在读 / FINISHED-已读',
  `current_chapter`  INT          NOT NULL DEFAULT 0 COMMENT '当前已读章节数',
  `progress_percent` DECIMAL(5,2) NOT NULL DEFAULT 0.00 COMMENT '阅读进度百分比（0.00~100.00）',
  `created_at`       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '加入书架时间',
  `updated_at`       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '进度更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_book` (`user_id`, `book_id`),
  KEY `idx_shelf_user_status` (`user_id`, `read_status`, `updated_at` DESC),
  CONSTRAINT `fk_shelf_user` FOREIGN KEY (`user_id`) REFERENCES `sys_user` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_shelf_book` FOREIGN KEY (`book_id`) REFERENCES `book` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='个人书架与章节进度表';
