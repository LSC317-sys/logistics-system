package com.example.logisticsbackend.dto;

import lombok.Data;

@Data
public class CustomerLoginResponse {
    private String token;
    private Long userId;
    private String phone;
    private String nickname;
}
