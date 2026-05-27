package com.example.logisticsbackend.common;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

import javax.crypto.SecretKey;
import java.util.Date;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * JWT 工具类（jjwt 0.12.6 + Spring Boot 3.x 适配）
 *
 * 面试知识点：
 * - JWT 三部分：Header.Payload.Signature
 * - HS256 对称加密，密钥至少 256 位（32 字节）
 * - 无状态认证，服务端不存 session
 * - 密钥从配置文件注入，避免硬编码（安全最佳实践）
 * - @PostConstruct 保证 Spring 初始化完成后，将实例值同步到静态变量
 *   这样现有调用方无需改动代码（仍用 JwtUtil.generateToken(...) 静态调用）
 */
@Component
public class JwtUtil {

    @Value("${jwt.secret}")
    private String secret;

    @Value("${jwt.expiration}")
    private long expiration;

    /** Spring Bean 初始化完成后，同步到静态变量 */
    private static String SECRET;
    private static long EXPIRATION;

    @jakarta.annotation.PostConstruct
    public void init() {
        SECRET = this.secret;
        EXPIRATION = this.expiration;
    }

    private static SecretKey getKey() {
        return Keys.hmacShaKeyFor(SECRET.getBytes());
    }

    // ==================== 公开静态方法 ====================

    public static String generateToken(Map<String, Object> claims) {
        return Jwts.builder()
                .claims(claims)
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + EXPIRATION))
                .signWith(getKey())
                .compact();
    }

    public static Claims parseToken(String token) {
        return Jwts.parser()
                .verifyWith(getKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public static boolean isTokenExpired(String token) {
        try {
            Claims claims = parseToken(token);
            return claims.getExpiration().before(new Date());
        } catch (Exception e) {
            return true;
        }
    }

    public static Long getUserId(String token) {
        Claims claims = parseToken(token);
        Object userId = claims.get("userId");
        if (userId == null) {
            return null;
        }
        return Long.valueOf(userId.toString());
    }

    public static String getUsername(String token) {
        Claims claims = parseToken(token);
        return claims.get("username", String.class);
    }

    public static String generateRefreshToken(Map<String, Object> claims) {
        // refresh_token 有效期 7 天
        return Jwts.builder()
                .claims(claims)
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + EXPIRATION * 7))
                .signWith(getKey())
                .compact();
    }

    public static String getRole(String token) {
        Claims claims = parseToken(token);
        return claims.get("role", String.class);
    }
}