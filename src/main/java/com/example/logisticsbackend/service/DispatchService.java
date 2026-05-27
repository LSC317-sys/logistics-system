package com.example.logisticsbackend.service;

import com.example.logisticsbackend.common.Result;

import java.util.List;
import java.util.Map;

public interface DispatchService {
    Result<Void> dispatchOrder(Long orderId, Long courierId);
    Result<Void> dispatch(Long orderId, Long courierId);
    Result<Map<String, Object>> autoDispatch();
    Result<Map<String, Object>> batchDispatch(List<Long> orderIds);

    /**
     * 获取某订单的候选配送员列表（含五维评分）
     * 结果缓存 10 秒，减少重复 Haversine 计算
     */
    List<Map<String, Object>> getCandidates(Long orderId);
}
