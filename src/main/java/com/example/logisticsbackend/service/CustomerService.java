package com.example.logisticsbackend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.logisticsbackend.common.JwtUtil;
import com.example.logisticsbackend.common.Result;
import com.example.logisticsbackend.dto.CustomerLoginRequest;
import com.example.logisticsbackend.dto.CustomerLoginResponse;
import com.example.logisticsbackend.dto.CustomerRegisterRequest;
import com.example.logisticsbackend.entity.UserCustomer;
import com.example.logisticsbackend.mapper.UserCustomerMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

@Service
public class CustomerService {

    @Autowired
    private UserCustomerMapper userCustomerMapper;

    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    /** 注册 */
    public Result<?> register(CustomerRegisterRequest request) {
        if (request.getPhone() == null || !request.getPhone().matches("^1[3-9]\\d{9}$")) {
            return Result.error(400, "请输入正确的手机号");
        }
        if (request.getPassword() == null || request.getPassword().length() < 6) {
            return Result.error(400, "密码至少6位");
        }

        Long count = userCustomerMapper.selectCount(
                new LambdaQueryWrapper<UserCustomer>().eq(UserCustomer::getPhone, request.getPhone()));
        if (count > 0) {
            return Result.error(400, "该手机号已注册");
        }

        UserCustomer user = new UserCustomer();
        user.setPhone(request.getPhone());
        user.setPassword(encoder.encode(request.getPassword()));
        user.setNickname(request.getNickname() != null ? request.getNickname() : "用户" + request.getPhone().substring(7));
        user.setStatus(1);
        userCustomerMapper.insert(user);

        return Result.success("注册成功");
    }

    /** 登录 */
    public Result<CustomerLoginResponse> login(CustomerLoginRequest request) {
        if (request.getPhone() == null || request.getPassword() == null) {
            return Result.error(400, "手机号和密码不能为空");
        }

        UserCustomer user = userCustomerMapper.selectOne(
                new LambdaQueryWrapper<UserCustomer>().eq(UserCustomer::getPhone, request.getPhone()));
        if (user == null) {
            return Result.error(401, "手机号未注册");
        }
        if (!encoder.matches(request.getPassword(), user.getPassword())) {
            return Result.error(401, "密码错误");
        }
        if (user.getStatus() != null && user.getStatus() == 0) {
            return Result.error(403, "账号已禁用");
        }

        Map<String, Object> claims = new HashMap<>();
        claims.put("userId", user.getId());
        claims.put("phone", user.getPhone());
        claims.put("role", "CUSTOMER");
        String token = JwtUtil.generateToken(claims);

        CustomerLoginResponse resp = new CustomerLoginResponse();
        resp.setToken(token);
        resp.setUserId(user.getId());
        resp.setPhone(user.getPhone());
        resp.setNickname(user.getNickname());

        return Result.success(resp);
    }

    /** 根据 token 获取用户 */
    public UserCustomer getUserFromToken(String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) return null;
        try {
            String token = authHeader.substring(7);
            Long userId = JwtUtil.getUserId(token);
            return userCustomerMapper.selectById(userId);
        } catch (Exception e) {
            return null;
        }
    }

    /** 修改个人资料 */
    public Result<?> updateProfile(Long userId, String nickname) {
        UserCustomer user = userCustomerMapper.selectById(userId);
        if (user == null) return Result.error(404, "用户不存在");

        if (nickname != null && !nickname.isBlank()) {
            user.setNickname(nickname.trim());
            userCustomerMapper.updateById(user);
        }
        return Result.success("保存成功");
    }

    /** 修改密码 */
    public Result<?> changePassword(Long userId, String oldPassword, String newPassword) {
        UserCustomer user = userCustomerMapper.selectById(userId);
        if (user == null) return Result.error(404, "用户不存在");

        if (!encoder.matches(oldPassword, user.getPassword())) {
            return Result.error(400, "原密码错误");
        }
        if (newPassword == null || newPassword.length() < 6) {
            return Result.error(400, "新密码至少6位");
        }

        user.setPassword(encoder.encode(newPassword));
        userCustomerMapper.updateById(user);
        return Result.success("密码修改成功");
    }
}