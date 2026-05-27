package com.example.logisticsbackend;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@MapperScan("com.example.logisticsbackend.mapper")
@EnableCaching
@EnableScheduling
public class LogisticsBackendApplication {

    public static void main(String[] args) {
        SpringApplication.run(LogisticsBackendApplication.class, args);
        System.out.println("========================================");
        System.out.println("物流配送系统后端启动成功！");
        System.out.println("========================================");
        System.out.println("http://localhost:8080");
    }

}
