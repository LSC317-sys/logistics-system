package com.example.logisticsbackend.service;

import com.example.logisticsbackend.common.Result;
import com.example.logisticsbackend.entity.Notification;

import java.util.List;

public interface NotificationService {
    Result<List<Notification>> listByUser(Long userId, String role);
    Result<Integer> countUnread(Long userId, String role);
    Result<Void> markRead(Long id);
    Result<Void> markAllRead(Long userId, String role);
    void create(Long userId, String role, String title, String content, Long refId);
}