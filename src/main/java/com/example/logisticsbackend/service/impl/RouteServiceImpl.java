package com.example.logisticsbackend.service.impl;

import com.example.logisticsbackend.service.RouteService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 路线规划服务实现
 *
 * 路线规划（地理编码 + 驾车路线）由前端 AMap JS SDK 完成：
 * - 前端 AMap.Geocoder：地址 → 经纬度（不受 key 类型限制）
 * - 前端 AMap.Driving：驾车路线 + 真实距离/时间
 *
 * 本服务仅提供 Haversine 直线距离估算（兜底方案）
 */
@Service
public class RouteServiceImpl implements RouteService {

    private static final double EARTH_R = 6371.0; // 地球半径（公里）

    @Override
    public double calculateDistance(double lng1, double lat1, double lng2, double lat2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        return EARTH_R * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }
}
