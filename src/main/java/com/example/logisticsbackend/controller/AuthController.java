package com.example.logisticsbackend.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.logisticsbackend.common.JwtUtil;
import io.jsonwebtoken.Claims;
import com.example.logisticsbackend.common.Result;
import com.example.logisticsbackend.dto.LoginRequest;
import com.example.logisticsbackend.dto.LoginResponse;
import com.example.logisticsbackend.dto.RegisterRequest;
import com.example.logisticsbackend.entity.User;
import com.example.logisticsbackend.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import jakarta.validation.Valid;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.*;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;

import java.util.HashMap;
import java.util.Map;

@Tag(name = "登录注册")
@RestController
@RequestMapping("/auth")
public class AuthController {

    @Autowired
    private UserService userService;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    @Operation(summary = "用户登录")
    @PostMapping("/login")
    public Result<LoginResponse> login(@RequestBody LoginRequest request) {
        User user = userService.getByUsername(request.getUsername());

        if (user == null) {
            return Result.error(401, "Username or password incorrect");
        }

        if (!encoder.matches(request.getPassword(), user.getPassword())) {
            return Result.error(401, "Username or password incorrect");
        }

        if (user.getStatus() != null && user.getStatus() == 0) {
            return Result.error(403, "Account disabled");
        }

        Map<String, Object> claims = new HashMap<>();
        claims.put("userId", user.getId());
        claims.put("username", user.getUsername());
        claims.put("role", user.getRole());
        String token = JwtUtil.generateToken(claims);
        String refreshToken = JwtUtil.generateRefreshToken(claims);

        return Result.success(new LoginResponse(token, user, refreshToken));
    }

    @Operation(summary = "配送员注册")
    @PostMapping("/register")
    public Result<String> register(@RequestBody @Valid RegisterRequest request) {
        Long existCount = userService.countByUsername(request.getUsername());
        if (existCount > 0) {
            return Result.error(400, "Username already exists");
        }

        if (!"COURIER".equals(request.getRole())) {
            return Result.error(403, "Cannot register this role");
        }

        User user = new User();
        user.setUsername(request.getUsername());
        user.setPassword(encoder.encode(request.getPassword()));
        user.setRealName(request.getRealName());
        user.setPhone(request.getPhone());
        user.setRole("COURIER");
        user.setStatus(1);
        
        userService.save(user);
        return Result.success("Registration successful");
    }

    /** Token 刷新：用 refresh_token 换取新的 access_token */
    @Operation(summary = "刷新Token")
    @PostMapping("/refresh")
    public Result<Map<String, Object>> refresh(@RequestBody Map<String, String> body) {
        String refreshToken = body.get("refreshToken");
        if (refreshToken == null || refreshToken.isEmpty()) {
            return Result.error(400, "refreshToken required");
        }
        try {
            Claims claims = JwtUtil.parseToken(refreshToken);
            Long userId = Long.valueOf(claims.get("userId").toString());
            String username = claims.get("username", String.class);
            String role = claims.get("role", String.class);

            Map<String, Object> newClaims = new HashMap<>();
            newClaims.put("userId", userId);
            newClaims.put("username", username);
            newClaims.put("role", role);
            String newToken = JwtUtil.generateToken(newClaims);

            Map<String, Object> data = new HashMap<>();
            data.put("token", newToken);
            return Result.success(data);
        } catch (Exception e) {
            return Result.error(401, "refreshToken invalid or expired");
        }
    }
}