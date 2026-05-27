
package com.example.logisticsbackend.controller;

import com.example.logisticsbackend.common.JwtUtil;
import com.example.logisticsbackend.common.Result;
import com.example.logisticsbackend.dto.CustomerLoginRequest;
import com.example.logisticsbackend.dto.CustomerLoginResponse;
import com.example.logisticsbackend.dto.CustomerRegisterRequest;
import com.example.logisticsbackend.entity.UserCustomer;
import com.example.logisticsbackend.mapper.UserCustomerMapper;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * UserCustomerController 纯单元测试
 */
@ExtendWith(MockitoExtension.class)
class UserCustomerControllerTest {

    @Mock
    private UserCustomerMapper userCustomerMapper;

    @InjectMocks
    private UserCustomerController userCustomerController;

    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    private CustomerRegisterRequest validRegisterReq;
    private CustomerLoginRequest validLoginReq;
    private UserCustomer sampleUser;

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
        validRegisterReq = new CustomerRegisterRequest();
        validRegisterReq.setPhone("13800138000");
        validRegisterReq.setPassword("123456");
        validRegisterReq.setNickname("测试用户");

        validLoginReq = new CustomerLoginRequest();
        validLoginReq.setPhone("13800138000");
        validLoginReq.setPassword("123456");

        sampleUser = new UserCustomer();
        sampleUser.setId(1L);
        sampleUser.setPhone("13800138000");
        sampleUser.setPassword(encoder.encode("123456"));
        sampleUser.setNickname("测试用户");
        sampleUser.setStatus(1);
    }

    @Nested
    @DisplayName("POST /user/auth/register - 用户注册")
    class RegisterTests {

        @Test
        @DisplayName("正常注册应成功")
        void register_ValidPhone_Success() {
            when(userCustomerMapper.selectCount(any())).thenReturn(0L);
            when(userCustomerMapper.insert(any(UserCustomer.class))).thenReturn(1);

            Result<?> result = userCustomerController.register(validRegisterReq);

            assertEquals(200, result.getCode());
        }

        @Test
        @DisplayName("手机号格式不正确应返回400")
        void register_InvalidPhone_Returns400() {
            validRegisterReq.setPhone("12345");

            Result<?> result = userCustomerController.register(validRegisterReq);

            assertEquals(400, result.getCode());
        }

        @Test
        @DisplayName("密码长度不足6位应返回400")
        void register_ShortPassword_Returns400() {
            validRegisterReq.setPassword("123");

            Result<?> result = userCustomerController.register(validRegisterReq);

            assertEquals(400, result.getCode());
        }

        @Test
        @DisplayName("手机号已注册应返回400")
        void register_DuplicatePhone_Returns400() {
            when(userCustomerMapper.selectCount(any())).thenReturn(1L);

            Result<?> result = userCustomerController.register(validRegisterReq);

            assertEquals(400, result.getCode());
        }

        @Test
        @DisplayName("未填写昵称时自动生成默认昵称")
        void register_NoNickname_GeneratesDefault() {
            validRegisterReq.setNickname(null);
            when(userCustomerMapper.selectCount(any())).thenReturn(0L);

            // insert 时捕获参数
            when(userCustomerMapper.insert(any(UserCustomer.class))).thenAnswer(invocation -> {
                UserCustomer u = invocation.getArgument(0);
                assertNotNull(u.getNickname());
                return 1;
            });

            Result<?> result = userCustomerController.register(validRegisterReq);

            assertEquals(200, result.getCode());
            verify(userCustomerMapper).insert(Mockito.<UserCustomer>argThat(u -> u.getNickname() != null));
        }
    }

    @Nested
    @DisplayName("POST /user/auth/login - 用户登录")
    class LoginTests {

        @Test
        @DisplayName("手机号和密码正确应返回token")
        void login_ValidCredentials_ReturnsToken() {
            when(userCustomerMapper.selectOne(any())).thenReturn(sampleUser);

            Result<CustomerLoginResponse> result = userCustomerController.login(validLoginReq);

            assertEquals(200, result.getCode());
            assertNotNull(result.getData().getToken());
            assertEquals("13800138000", result.getData().getPhone());
        }

        @Test
        @DisplayName("手机号未注册应返回401")
        void login_PhoneNotRegistered_Returns401() {
            when(userCustomerMapper.selectOne(any())).thenReturn(null);

            Result<CustomerLoginResponse> result = userCustomerController.login(validLoginReq);

            assertEquals(401, result.getCode());
        }

        @Test
        @DisplayName("密码错误应返回401")
        void login_WrongPassword_Returns401() {
            when(userCustomerMapper.selectOne(any())).thenReturn(sampleUser);
            CustomerLoginRequest wrongReq = new CustomerLoginRequest();
            wrongReq.setPhone("13800138000");
            wrongReq.setPassword("wrongpassword");

            Result<CustomerLoginResponse> result = userCustomerController.login(wrongReq);

            assertEquals(401, result.getCode());
        }

        @Test
        @DisplayName("账号被禁用应返回403")
        void login_DisabledAccount_Returns403() {
            sampleUser.setStatus(0);
            when(userCustomerMapper.selectOne(any())).thenReturn(sampleUser);

            Result<CustomerLoginResponse> result = userCustomerController.login(validLoginReq);

            assertEquals(403, result.getCode());
        }
    }

    @Nested
    @DisplayName("GET /user/auth/me - 获取当前用户")
    class GetCurrentUserTests {

        @Test
        @DisplayName("有效token应返回用户信息")
        void getCurrentUser_ValidToken_ReturnsUserInfo() {
            java.util.Map<String, Object> claims = new java.util.HashMap<>();
            claims.put("userId", 1L);
            claims.put("phone", "13800138000");
            claims.put("role", "CUSTOMER");
            String validToken = JwtUtil.generateToken(claims);

            when(userCustomerMapper.selectById(1L)).thenReturn(sampleUser);

            Result<?> result = userCustomerController.getCurrentUser("Bearer " + validToken);

            assertEquals(200, result.getCode());
        }

        @Test
        @DisplayName("缺少Authorization头应返回401")
        void getCurrentUser_MissingHeader_Returns401() {
            Result<?> result = userCustomerController.getCurrentUser(null);

            assertEquals(401, result.getCode());
        }

        @Test
        @DisplayName("无效token应返回401")
        void getCurrentUser_InvalidToken_Returns401() {
            Result<?> result = userCustomerController.getCurrentUser("Bearer invalid-token");

            assertEquals(401, result.getCode());
        }
    }
}
