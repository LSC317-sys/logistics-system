package com.example.logisticsbackend.service.impl;

import com.example.logisticsbackend.common.Result;
import com.example.logisticsbackend.entity.Notification;
import com.example.logisticsbackend.mapper.NotificationMapper;
import com.example.logisticsbackend.service.NotificationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;

@Service
public class NotificationServiceImpl implements NotificationService {

    @Autowired
    private NotificationMapper notificationMapper;

    @Override
    public Result<List<Notification>> listByUser(Long userId, String role) {
        return Result.success(notificationMapper.selectByUser(userId, role));
    }

    @Override
    public Result<Integer> countUnread(Long userId, String role) {
        return Result.success(notificationMapper.countUnread(userId, role));
    }

    @Override
    public Result<Void> markRead(Long id) {
        notificationMapper.markRead(id);
        return Result.success();
    }

    @Override
    public Result<Void> markAllRead(Long userId, String role) {
        notificationMapper.markAllRead(userId, role);
        return Result.success();
    }

    @Override
    public void create(Long userId, String role, String title, String content, Long refId) {
        Notification notif = new Notification();
        notif.setUserId(userId);
        notif.setUserRole(role);
        notif.setTitle(title);
        notif.setContent(content);
        notif.setIsRead(0);
        notif.setRefId(refId);
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        notif.setCreateTime(sdf.format(new Date()));
        notificationMapper.insert(notif);
    }
}