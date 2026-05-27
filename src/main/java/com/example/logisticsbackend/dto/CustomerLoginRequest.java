package com.example.logisticsbackend.dto;

import lombok.Data;

@Data
public class CustomerLoginRequest {
    private String phone;
    private String password;
}
