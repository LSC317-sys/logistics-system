package com.example.logisticsbackend.dto;

import lombok.Data;
import com.example.logisticsbackend.entity.User;

@Data
public class LoginResponse {
    private String token;
    private String refreshToken;
    private Long userId;
    private String username;
    private String realName;
    private String role;

    public LoginResponse(String token, User user, String refreshToken) {
        this.token = token;
        this.refreshToken = refreshToken;
        this.userId = user.getId();
        this.username = user.getUsername();
        this.realName = user.getRealName();
        this.role = user.getRole();
    }
}
