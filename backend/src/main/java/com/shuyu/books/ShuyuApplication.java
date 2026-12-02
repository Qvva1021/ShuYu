package com.shuyu.books;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 「书屿」经典文学目录与阅读书架平台后端启动类。
 */
@SpringBootApplication
@MapperScan("com.shuyu.books.mapper")
public class ShuyuApplication {

    public static void main(String[] args) {
        SpringApplication.run(ShuyuApplication.class, args);
    }
}
