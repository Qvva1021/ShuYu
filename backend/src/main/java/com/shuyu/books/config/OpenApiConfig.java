package com.shuyu.books.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * SpringDoc OpenAPI (Swagger) 文档配置。
 * 启动项目后可访问 /swagger-ui.html 查看和测试所有接口。
 */
@Configuration // 告诉 Spring 这是一个配置类，交给容器管理
public class OpenApiConfig {

    @Bean // 把返回的对象放进 Spring 容器，供 Swagger 自动读取展示
    public OpenAPI shuyuOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("书屿 · 中文经典文学目录与阅读书架 API")
                        .description("基于 zhanyao/bqgmz-catalog 公版书目元数据构建，严格三层架构 REST 接口文档。")
                        .version("v1.0.0")
                        .contact(new Contact().name("书屿项目组"))
                        .license(new License().name("数据来源：bqgmz-catalog（公有领域 / CC BY-SA 4.0）")));
    }
}
