package com.eldercare;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 社区养老服务与健康监测可视化系统 —— 后端服务入口
 */
@SpringBootApplication
@MapperScan("com.eldercare.mapper")
public class ElderCareApplication {

    public static void main(String[] args) {
        SpringApplication.run(ElderCareApplication.class, args);
    }
}
