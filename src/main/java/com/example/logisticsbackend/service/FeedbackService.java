package com.example.logisticsbackend.service;

import com.example.logisticsbackend.common.Result;
import com.example.logisticsbackend.entity.Feedback;

public interface FeedbackService {
    Result<Void> submit(Feedback feedback);
    Result<?> listAll();
    Result<?> listMy(Long submitterId, String role);
    Result<Void> reply(Long id, String reply, String adminName);
}