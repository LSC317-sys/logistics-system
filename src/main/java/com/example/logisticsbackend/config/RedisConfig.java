package com.example.logisticsbackend.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.StringRedisSerializer;

/**
 * Redis 配置
 *
 * 面试知识点：
 * - RedisTemplate：Spring 操作 Redis 的核心类，支持任意对象序列化
 * - StringRedisSerializer：Key 使用字符串序列化，查询方便
 * - GenericJackson2JsonRedisSerializer：Value 使用 JSON 序列化，兼容 Java 对象
 * - Redis 默认是异步刷盘，但这里缓存的是计算结果，不需要 fsync 语义
 */
@Configuration
public class RedisConfig {

    @Bean
    public RedisTemplate<String, Object> redisTemplate(RedisConnectionFactory factory) {
        RedisTemplate<String, Object> template = new RedisTemplate<>();
        template.setConnectionFactory(factory);
        // 全部用 String 序列化，避免复杂对象序列化失败
        template.setKeySerializer(new StringRedisSerializer());
        template.setValueSerializer(new StringRedisSerializer());
        template.setHashKeySerializer(new StringRedisSerializer());
        template.setHashValueSerializer(new StringRedisSerializer());
        template.afterPropertiesSet();
        return template;
    }
}
