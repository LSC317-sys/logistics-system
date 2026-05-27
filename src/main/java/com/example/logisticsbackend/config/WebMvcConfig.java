package com.example.logisticsbackend.config;

import com.example.logisticsbackend.interceptor.JwtInterceptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Web 配置：注册 JWT 拦截器 + 全局 CORS
 *
 * 面试知识点：
 * - addInterceptors：注册拦截器，白名单放行 /auth/**、/ws/**、/error
 * - addCorsMappings：全局 CORS 配置，所有 Controller 的 @CrossOrigin 均可删除
 * - 拦截器在 CORS 之前执行，所以 OPTIONS 预检会在拦截器层被放行
 */
@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    @Autowired
    private JwtInterceptor jwtInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(jwtInterceptor)
                .addPathPatterns("/**")
                .excludePathPatterns(
                        "/auth/login",
                        "/auth/register",
                        //"/auth/info", // 已移除——需认证后才可访问
                        "/orders/geocode-batch",  // 批量地理编码（管理员用）
                        "/orders/geocode",        // 坐标回填
                        "/ws/**",
                        "/error",
                        "/doc.html",              // Knife4j 文档 UI
                        "/swagger-ui/**",          // Swagger UI 资源
                        "/v3/api-docs/**",         // SpringDoc OpenAPI 端点
                        "/webjars/**",             // Swagger 静态资源
                        "/favicon.ico",
                        "/user/auth/**"
                );
    }

    /**
     * 全局 CORS 配置
     * 等价于所有 Controller 的 @CrossOrigin(origins = "*")
     * 比分散注解更推荐：配置集中、易维护
     */
    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**")
                .allowedOriginPatterns("*")
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                .allowedHeaders("*")
                .allowCredentials(true)
                .maxAge(3600);
    }
}
