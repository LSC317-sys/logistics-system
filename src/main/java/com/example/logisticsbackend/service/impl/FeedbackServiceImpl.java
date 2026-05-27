package com.example.logisticsbackend.service.impl;

import com.example.logisticsbackend.common.Result;
import com.example.logisticsbackend.entity.Feedback;
import com.example.logisticsbackend.mapper.FeedbackMapper;
import com.example.logisticsbackend.service.FeedbackService;
import com.example.logisticsbackend.service.NotificationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.text.SimpleDateFormat;
import java.util.Date;

@Service
public class FeedbackServiceImpl implements FeedbackService {

    @Autowired
    private FeedbackMapper feedbackMapper;

    @Autowired
    private NotificationService notificationService;

    @Override
    public Result<Void> submit(Feedback feedback) {
        if (feedback.getTitle() == null || feedback.getTitle().trim().isEmpty()) {
            return Result.error("标题不能为空");
        }
        if (feedback.getContent() == null || feedback.getContent().trim().isEmpty()) {
            return Result.error("内容不能为空");
        }
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        feedback.setCreateTime(sdf.format(new Date()));
        feedback.setUpdateTime(feedback.getCreateTime());
        feedback.setStatus(0);
        feedbackMapper.insert(feedback);

        // 通知管理员有新反馈
        notificationService.create(
                1L, "ADMIN",
                "新反馈：" + feedback.getTitle(),
                feedback.getSubmitterName() + "（" + feedback.getSubmitterRole() + "）提交了一条反馈",
                feedback.getId()
        );

        return Result.success();
    }

    @Override
    public Result<?> listAll() {
        return Result.success(feedbackMapper.selectAllOrdered());
    }

    @Override
    public Result<?> listMy(Long submitterId, String role) {
        return Result.success(feedbackMapper.selectBySubmitter(submitterId, role));
    }

    @Override
    public Result<Void> reply(Long id, String reply, String adminName) {
        feedbackMapper.updateReply(id, reply);

        // 通知提交者反馈已回复
        Feedback fb = feedbackMapper.selectById(id);
        if (fb != null) {
            notificationService.create(
                    fb.getSubmitterId(), fb.getSubmitterRole(),
                    "反馈已回复：" + fb.getTitle(),
                    "管理员" + adminName + " 已回复您的反馈",
                    fb.getId()
            );
        }
        return Result.success();
    }
}