package com.example.logisticsbackend.controller;

import com.example.logisticsbackend.common.Result;
import com.example.logisticsbackend.entity.Feedback;
import com.example.logisticsbackend.service.FeedbackService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Tag(name = "用户反馈")
@RestController
@RequestMapping("/feedback")
public class FeedbackController {

    @Autowired
    private FeedbackService feedbackService;

    @Operation(summary = "提交反馈")
    @PostMapping
    public Result<Void> submit(@RequestBody Feedback feedback) {
        return feedbackService.submit(feedback);
    }

    @Operation(summary = "管理员查询所有反馈")
    @GetMapping
    public Result<?> listAll() {
        return feedbackService.listAll();
    }

    @Operation(summary = "查询我的反馈")
    @GetMapping("/my")
    public Result<?> listMy(@RequestParam Long submitterId, @RequestParam String role) {
        return feedbackService.listMy(submitterId, role);
    }

    @Operation(summary = "管理员回复反馈")
    @PutMapping("/{id}/reply")
    public Result<Void> reply(@PathVariable Long id, @RequestBody Map<String, String> body) {
        return feedbackService.reply(id, body.get("reply"), body.getOrDefault("adminName", "管理员"));
    }
}