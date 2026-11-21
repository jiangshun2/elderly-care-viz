package com.eldercare.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * OpenAPI / Knife4j 文档配置：访问 http://127.0.0.1:8080/doc.html
 */
@Configuration
public class Knife4jConfig {

    @Bean
    public OpenAPI eldercareOpenAPI() {
        return new OpenAPI().info(new Info()
                .title("社区养老服务与健康监测可视化系统 - 接口文档")
                .description("六大业务模块共 33 个只读统计接口，统一响应体 { code, message, data }")
                .version("1.0.0")
                .contact(new Contact().name("eldercare")));
    }
}
