package com.example.logisticsbackend.service;

import com.example.logisticsbackend.entity.User;

public interface UserService {
    User getByUsername(String username);
    Long countByUsername(String username);
    boolean save(User user);
}
