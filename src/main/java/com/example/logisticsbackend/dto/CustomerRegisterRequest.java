package com.example.logisticsbackend.dto;

import lombok.Data;

@Data
public class CustomerRegisterRequest {
    private String phone;
    private String password;
    private String nickname;
}
