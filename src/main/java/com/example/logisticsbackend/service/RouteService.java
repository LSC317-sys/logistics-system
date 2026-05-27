package com.example.logisticsbackend.service;

import java.util.Map;

/**
 * 路线规划服务
 *
 * 实现说明：
 * 路线规划（地理编码 + 驾车路线）由前端 AMap JS SDK 直接完成，
 * 因为 JS SDK 的 key 不受 WebService key 类型限制，且浏览器端天然可用。
 *
 * 本服务仅提供 Haversine 直线距离估算（兜底方案）
 */
public interface RouteService {

    /**
     * 计算两点间的直线距离（公里），Haversine 公式
     * 用于路线不可用时的兜底估算
     */
    double calculateDistance(double lng1, double lat1, double lng2, double lat2);
}
