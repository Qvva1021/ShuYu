package com.shuyu.books.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 经典图书实体类（Entity 层：和数据库 book 表字段一一对应）。
 */
@Data // Lombok 自动生成全部字段的 get/set、toString 等方法
@NoArgsConstructor // 自动生成无参构造器
@AllArgsConstructor // 自动生成全参构造器
@TableName("book") // MyBatis-Plus 注解：声明这个类对应数据库里的 book 表
@Schema(description = "经典图书信息")
public class Book {

    /**
     * 主键 ID：IdType.AUTO 表示使用数据库自增主键
     */
    @TableId(type = IdType.AUTO)
    @Schema(description = "图书主键 ID", example = "135")
    private Long id;

    @Schema(description = "数据源原始编号", example = "cc0bdf92e204")
    private String sourceUid;

    @Schema(description = "书名", example = "红楼梦")
    private String title;

    @Schema(description = "书名拼音首字母（A-Z 或 #）", example = "H")
    private String titleInitial;

    @Schema(description = "书名全拼", example = "hongloumeng")
    private String titlePinyin;

    @Schema(description = "作者", example = "曹雪芹")
    private String author;

    @Schema(description = "朝代", example = "清")
    private String dynasty;

    @Schema(description = "语种代码", example = "zh")
    private String language;

    @Schema(description = "国家或地区", example = "中国")
    private String country;

    @Schema(description = "章节单位", example = "回")
    private String chapterUnit;

    @Schema(description = "总章节数", example = "120")
    private Integer chapterCount;

    @Schema(description = "总字数", example = "729481")
    private Long wordCount;

    @Schema(description = "来源库", example = "daizhige;scripta;wenshuoge")
    private String sourceSite;

    @Schema(description = "公共领域原书外链", example = "https://www.bqgmz.top/b/cc0bdf92e204/")
    private String sourceUrl;

    @Schema(description = "去重指纹")
    private String fingerprint;

    @Schema(description = "加入书架人数（热度）", example = "0")
    private Integer shelfCount;

    @Schema(description = "状态：1上架 0下架", example = "1")
    private Integer status;

    @Schema(description = "入库时间")
    private LocalDateTime createdAt;

    @Schema(description = "更新时间")
    private LocalDateTime updatedAt;
}
