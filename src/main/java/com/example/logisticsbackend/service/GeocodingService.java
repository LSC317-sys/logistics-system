package com.example.logisticsbackend.service;

import java.util.Map;

/**
 * 地理编码服务接口
 *
 * 面试知识点：
 * - Service 接口定义业务契约，便于替换实现
 * - 返回 Map 包含 lng（经度）、lat（纬度）、formattedAddress（格式化地址）
 * - 返回 null 表示编码失败
 */
public interface GeocodingService {

    /**
     * 将文字地址解析为经纬度坐标
     *
     * @param address 地址文字，如 "北京市朝阳区望京SOHO"
     * @return 包含 lng、lat、formattedAddress 的 Map，解析失败返回 null
     */
    Map<String, String> geocode(String address);
}
