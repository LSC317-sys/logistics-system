package com.example.logisticsbackend.config;

import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * MyBatis Plus 配置
 *
 * 面试知识点：
 * - MyBatis Plus 3.5.9 分页由 MybatisPlusInnerInterceptorAutoConfiguration 自动配置
 * - 但若用户手动定义 MybatisPlusInterceptor Bean，自动配置会被覆盖
 * - 因此必须显式添加 PaginationInnerInterceptor 才能保证分页生效
 */
@Configuration
public class MybatisPlusConfig {

    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor() {
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        interceptor.addInnerInterceptor(new PaginationInnerInterceptor(DbType.MYSQL));
        return interceptor;
    }
}