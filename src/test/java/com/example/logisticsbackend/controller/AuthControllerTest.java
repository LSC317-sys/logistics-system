
package com.example.logisticsbackend.controller;

import com.example.logisticsbackend.common.JwtUtil;
import com.example.logisticsbackend.common.Result;
import com.example.logisticsbackend.dto.LoginRequest;
import com.example.logisticsbackend.dto.LoginResponse;
import com.example.logisticsbackend.dto.RegisterRequest;
import com.example.logisticsbackend.entity.User;
import com.example.logisticsbackend.service.UserService;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/**
 * AuthController 纯单元测试
 *
 * 不加载 Spring 容器，通过 Mockito 直接调用 Controller 方法
 */
@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock
    private UserService userService;

    @InjectMocks
    private AuthController authController;

    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    private LoginRequest validLoginReq;
    private RegisterRequest validRegisterReq;
    private User sampleUser;

    @BeforeAll
    static void initJwt() throws Exception {
        java.lang.reflect.Field secretField = JwtUtil.class.getDeclaredField("SECRET");
        secretField.setAccessible(true);
        secretField.set(null, "test-secret-key-that-is-at-least-32-bytes-long-for-hs256");

        java.lang.reflect.Field expField = JwtUtil.class.getDeclaredField("EXPIRATION");
        expField.setAccessible(true);
        expField.set(null, 3600000L);
    }

    @BeforeEach
    void setUp() {
        validLoginReq = new LoginRequest();
        validLoginReq.setUsername("admin");
        validLoginReq.setPassword("admin123");

        validRegisterReq = new RegisterRequest();
        validRegisterReq.setUsername("newcourier");
        validRegisterReq.setPassword("123456");
        validRegisterReq.setRealName("\u65b0\u914d\u9001\u5458");
        validRegisterReq.setPhone("13800138000");
        validRegisterReq.setRole("COURIER");

        sampleUser = new User();
        sampleUser.setId(1L);
        sampleUser.setUsername("admin");
        sampleUser.setPassword(encoder.encode("admin123"));
        sampleUser.setRole("ADMIN");
        sampleUser.setStatus(1);
    }

    @Nested
    @DisplayName("POST /auth/login - \u767b\u5f55")
    class LoginTests {

        @Test
        @DisplayName("\u7528\u6237\u540d\u5bc6\u7801\u6b63\u786e\u5e94\u8fd4\u56detoken\u548c\u7528\u6237\u4fe1\u606f")
        void login_ValidCredentials_ReturnsTokenAndUser() {
            when(userService.getByUsername("admin")).thenReturn(sampleUser);

            Result<LoginResponse> result = authController.login(validLoginReq);

            assertEquals(200, result.getCode());
            assertNotNull(result.getData());
            assertNotNull(result.getData().getToken());
            assertEquals("admin", result.getData().getUsername());
        }

        @Test
        @DisplayName("\u7528\u6237\u540d\u4e0d\u5b58\u5728\u5e94\u8fd4\u56de401")
        void login_UserNotFound_Returns401() {
            when(userService.getByUsername("admin")).thenReturn(null);

            Result<LoginResponse> result = authController.login(validLoginReq);

            assertEquals(401, result.getCode());
        }

        @Test
        @DisplayName("\u5bc6\u7801\u9519\u8bef\u5e94\u8fd4\u56de401")
        void login_WrongPassword_Returns401() {
            when(userService.getByUsername("admin")).thenReturn(sampleUser);
            LoginRequest wrongReq = new LoginRequest();
            wrongReq.setUsername("admin");
            wrongReq.setPassword("wrongpassword");

            Result<LoginResponse> result = authController.login(wrongReq);

            assertEquals(401, result.getCode());
        }

        @Test
        @DisplayName("\u8d26\u53f7\u88ab\u7981\u7528\u5e94\u8fd4\u56de403")
        void login_DisabledAccount_Returns403() {
            sampleUser.setStatus(0);
            when(userService.getByUsername("admin")).thenReturn(sampleUser);

            Result<LoginResponse> result = authController.login(validLoginReq);

            assertEquals(403, result.getCode());
        }
    }

    @Nested
    @DisplayName("POST /auth/register - \u6ce8\u518c")
    class RegisterTests {

        @Test
        @DisplayName("\u6ce8\u518c\u65b0\u914d\u9001\u5458\u5e94\u6210\u529f")
        void register_ValidRequest_Success() {
            when(userService.countByUsername("newcourier")).thenReturn(0L);
            when(userService.save(any(User.class))).thenReturn(true);

            Result<String> result = authController.register(validRegisterReq);

            assertEquals(200, result.getCode());
        }

        @Test
        @DisplayName("\u7528\u6237\u540d\u5df2\u5b58\u5728\u5e94\u8fd4\u56de400")
        void register_DuplicateUsername_Returns400() {
            when(userService.countByUsername("newcourier")).thenReturn(1L);

            Result<String> result = authController.register(validRegisterReq);

            assertEquals(400, result.getCode());
        }

        @Test
        @DisplayName("\u975eCOURIER\u89d2\u8272\u6ce8\u518c\u5e94\u8fd4\u56de403")
        void register_NotCourierRole_Returns403() {
            validRegisterReq.setRole("ADMIN");

            Result<String> result = authController.register(validRegisterReq);

            assertEquals(403, result.getCode());
        }
    }

    @Nested
    @DisplayName("POST /auth/refresh - Token\u5237\u65b0")
    class RefreshTests {

        @Test
        @DisplayName("\u6709\u6548\u7684refreshToken\u5e94\u8fd4\u56de\u65b0token")
        void refresh_ValidToken_ReturnsNewToken() {
            java.util.Map<String, Object> claims = new java.util.HashMap<>();
            claims.put("userId", 1L);
            claims.put("username", "admin");
            claims.put("role", "ADMIN");
            String validRefreshToken = JwtUtil.generateRefreshToken(claims);

            java.util.Map<String, String> body = new java.util.HashMap<>();
            body.put("refreshToken", validRefreshToken);

            Result<java.util.Map<String, Object>> result = authController.refresh(body);

            assertEquals(200, result.getCode());
            assertNotNull(result.getData());
            assertNotNull(result.getData().get("token"));
        }

        @Test
        @DisplayName("\u7f3a\u5c11refreshToken\u5e94\u8fd4\u56de400")
        void refresh_MissingToken_Returns400() {
            java.util.Map<String, String> body = new java.util.HashMap<>();

            Result<java.util.Map<String, Object>> result = authController.refresh(body);

            assertEquals(400, result.getCode());
        }
    }
}
