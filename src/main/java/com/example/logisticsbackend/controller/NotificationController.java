package com.example.logisticsbackend.controller;

import com.example.logisticsbackend.common.Result;
import com.example.logisticsbackend.entity.Notification;
import com.example.logisticsbackend.service.NotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "消息通知")
@RestController
@RequestMapping("/notification")
public class NotificationController {

    @Autowired
    private NotificationService notificationService;

    @Operation(summary = "获取我的通知列表")
    @GetMapping
    public Result<List<Notification>> list(@RequestParam Long userId, @RequestParam String role) {
        return notificationService.listByUser(userId, role);
    }

    @Operation(summary = "未读通知数")
    @GetMapping("/unread")
    public Result<Integer> countUnread(@RequestParam Long userId, @RequestParam String role) {
        return notificationService.countUnread(userId, role);
    }

    @Operation(summary = "标记单条已读")
    @PutMapping("/{id}/read")
    public Result<Void> markRead(@PathVariable Long id) {
        return notificationService.markRead(id);
    }

    @Operation(summary = "全部标记已读")
    @PutMapping("/read-all")
    public Result<Void> markAllRead(@RequestParam Long userId, @RequestParam String role) {
        return notificationService.markAllRead(userId, role);
    }
}