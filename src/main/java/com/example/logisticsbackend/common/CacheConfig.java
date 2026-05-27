package com.example.logisticsbackend.common;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import java.util.concurrent.TimeUnit;

@Configuration
public class CacheConfig {
    // 配送员空闲列表缓存（30秒）
    @Bean
    public Cache<String, Object> courierCache() {
        return Caffeine.newBuilder()
            .maximumSize(1000)
            .expireAfterWrite(30, TimeUnit.SECONDS)
            .recordStats()
            .build();
    }
    
    // 统计数据缓存（60秒）
    @Bean
    public Cache<String, Object> statsCache() {
        return Caffeine.newBuilder()
            .maximumSize(100)
            .expireAfterWrite(60, TimeUnit.SECONDS)
            .recordStats()
            .build();
    }
}