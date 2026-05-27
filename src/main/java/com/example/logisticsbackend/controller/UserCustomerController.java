package com.example.logisticsbackend.controller;

import com.example.logisticsbackend.common.Result;
import com.example.logisticsbackend.dto.CustomerLoginRequest;
import com.example.logisticsbackend.dto.CustomerLoginResponse;
import com.example.logisticsbackend.dto.CustomerRegisterRequest;
import com.example.logisticsbackend.entity.UserCustomer;
import com.example.logisticsbackend.service.CustomerService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;

import java.util.HashMap;
import java.util.Map;

@Tag(name = "用户端认证")
@RestController
@RequestMapping("/user/auth")
public class UserCustomerController {

    @Autowired
    private CustomerService customerService;

    /** 用户注册 */
    @Operation(summary = "用户注册")
    @PostMapping("/register")
    public Result<?> register(@RequestBody CustomerRegisterRequest request) {
        return customerService.register(request);
    }

    /** 用户登录 */
    @Operation(summary = "用户登录")
    @PostMapping("/login")
    public Result<CustomerLoginResponse> login(@RequestBody CustomerLoginRequest request) {
        return customerService.login(request);
    }

    /** 获取当前用户信息 */
    @Operation(summary = "获取当前用户信息")
    @GetMapping("/me")
    public Result<?> getCurrentUser(@RequestHeader("Authorization") String authHeader) {
        UserCustomer user = customerService.getUserFromToken(authHeader);
        if (user == null) {
            return Result.error(401, "token 失效或未登录");
        }
        Map<String, Object> data = new HashMap<>();
        data.put("userId", user.getId());
        data.put("phone", user.getPhone());
        data.put("nickname", user.getNickname());
        return Result.success(data);
    }

    /** 修改个人资料 */
    @Operation(summary = "修改个人资料")
    @PutMapping("/profile")
    public Result<?> updateProfile(
            @RequestHeader("Authorization") String authHeader,
            @RequestBody Map<String, String> body) {
        UserCustomer user = customerService.getUserFromToken(authHeader);
        if (user == null) return Result.error(401, "token 失效");
        return customerService.updateProfile(user.getId(), body.get("nickname"));
    }

    /** 修改密码 */
    @Operation(summary = "修改密码")
    @PutMapping("/password")
    public Result<?> changePassword(
            @RequestHeader("Authorization") String authHeader,
            @RequestBody Map<String, String> body) {
        UserCustomer user = customerService.getUserFromToken(authHeader);
        if (user == null) return Result.error(401, "token 失效");
        return customerService.changePassword(user.getId(), body.get("oldPassword"), body.get("newPassword"));
    }
}