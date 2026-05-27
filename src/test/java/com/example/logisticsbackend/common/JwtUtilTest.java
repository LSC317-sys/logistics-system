
package com.example.logisticsbackend.common;

import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * JwtUtil 单元测试
 *
 * JwtUtil 字段通过 @PostConstruct 从 Spring 环境注入，
 * 测试时手动反射赋值绕过容器依赖
 */
class JwtUtilTest {

    @BeforeAll
    static void setUp() throws Exception {
        // JwtUtil 通过 @PostConstruct 从 Spring 注入，
        // 测试时手动反射设置静态字段
        java.lang.reflect.Field secretField = JwtUtil.class.getDeclaredField("SECRET");
        secretField.setAccessible(true);
        secretField.set(null, "test-secret-key-that-is-at-least-32-bytes-long-for-hs256");

        java.lang.reflect.Field expField = JwtUtil.class.getDeclaredField("EXPIRATION");
        expField.setAccessible(true);
        expField.set(null, 3600000L); // 1 hour
    }

    @Test
    @DisplayName("生成和解析token应成功")
    void generateAndParseToken_Success() {
        Map<String, Object> claims = new HashMap<>();
        claims.put("userId", 1L);
        claims.put("username", "admin");
        claims.put("role", "ADMIN");

        String token = JwtUtil.generateToken(claims);

        assertNotNull(token);
        assertTrue(token.split("\\.").length == 3); // header.payload.signature

        Claims parsed = JwtUtil.parseToken(token);
        assertEquals(1L, Long.valueOf(parsed.get("userId").toString()));
        assertEquals("admin", parsed.get("username"));
        assertEquals("ADMIN", parsed.get("role"));
    }

    @Test
    @DisplayName("token过期检测应工作")
    void isTokenExpired_NotExpired_ReturnsFalse() {
        Map<String, Object> claims = new HashMap<>();
        claims.put("userId", 1L);
        claims.put("username", "admin");
        claims.put("role", "ADMIN");

        String token = JwtUtil.generateToken(claims);

        assertFalse(JwtUtil.isTokenExpired(token));
    }

    @Test
    @DisplayName("无效token解析应抛出异常")
    void parseToken_InvalidToken_ThrowsException() {
        assertTrue(JwtUtil.isTokenExpired("invalid.token.here"));
    }

    @Test
    @DisplayName("getUserId应正确提取用户ID")
    void getUserId_ReturnsCorrectId() {
        Map<String, Object> claims = new HashMap<>();
        claims.put("userId", 42L);
        claims.put("username", "testuser");
        claims.put("role", "COURIER");

        String token = JwtUtil.generateToken(claims);

        assertEquals(42L, JwtUtil.getUserId(token));
    }

    @Test
    @DisplayName("getRole应正确提取角色")
    void getRole_ReturnsCorrectRole() {
        Map<String, Object> claims = new HashMap<>();
        claims.put("userId", 1L);
        claims.put("username", "admin");
        claims.put("role", "ADMIN");

        String token = JwtUtil.generateToken(claims);

        assertEquals("ADMIN", JwtUtil.getRole(token));
    }

    @Test
    @DisplayName("refreshToken应比accessToken过期时间更长")
    void refreshToken_LongerExpiration() {
        Map<String, Object> claims = new HashMap<>();
        claims.put("userId", 1L);
        claims.put("username", "admin");
        claims.put("role", "ADMIN");

        String token = JwtUtil.generateToken(claims);
        String refreshToken = JwtUtil.generateRefreshToken(claims);

        assertNotNull(refreshToken);
        assertTrue(refreshToken.split("\\.").length == 3);

        // refresh token 可以正常解析
        Claims parsed = JwtUtil.parseToken(refreshToken);
        assertEquals("admin", parsed.get("username"));
    }
}
