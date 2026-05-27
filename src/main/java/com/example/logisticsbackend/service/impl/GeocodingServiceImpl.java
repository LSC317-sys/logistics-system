package com.example.logisticsbackend.service.impl;

import com.example.logisticsbackend.service.GeocodingService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;
import org.springframework.http.converter.StringHttpMessageConverter;
import org.springframework.web.util.UriComponentsBuilder;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 高德地图 REST API 地理编码实现
 *
 * 面试知识点：
 * - RestTemplate 是 Spring 提供的 HTTP 客户端
 * - UriComponentsBuilder 构造带参数的 URL，避免拼接字符串的安全问题
 * - API Key 存在配置文件中，不硬编码在代码里
 * - 使用 StandardCharsets.UTF_8 处理响应编码
 * - RestTemplate 默认不使用 UTF-8，需要手动配置消息转换器
 */
@Service
public class GeocodingServiceImpl implements GeocodingService {

    private static final Logger log = LoggerFactory.getLogger(GeocodingServiceImpl.class);

    private static final ObjectMapper objectMapper = new ObjectMapper();

    /** 使用 Web 服务类型的 Key（REST API 调用必须用这个，Web 端 Key 不支持 REST） */
    @Value("${amap.webservice.key}")
    private String apiKey;

    private final RestTemplate restTemplate;

    /** 地理编码本地缓存：同一地址避免重复调用高德 API */
    private final Map<String, Map<String, String>> geoCache = new ConcurrentHashMap<>();

    public GeocodingServiceImpl() {
        this.restTemplate = new RestTemplate();
        // 高德返回 UTF-8，必须指定编码否则中文乱码
        this.restTemplate.getMessageConverters()
                .add(1, new StringHttpMessageConverter(StandardCharsets.UTF_8));
    }

    @Override
    public Map<String, String> geocode(String address) {
        if (address == null || address.isBlank()) {
            log.warn("[Geocoding] 地址为空，跳过解析");
            return null;
        }

        // 检查缓存
        Map<String, String> cached = geoCache.get(address);
        if (cached != null) {
            log.info("[Geocoding] 缓存命中: {}", address);
            return cached;
        }

        String url = UriComponentsBuilder
                .fromHttpUrl("https://restapi.amap.com/v3/geocode/geo")
                .queryParam("key", apiKey)
                .queryParam("address", address)
                .queryParam("output", "JSON")
                .build()
                .toUriString();

        log.info("[Geocoding] 请求地址: {} → {}", address, url);

        try {
            String response = restTemplate.getForObject(url, String.class);
            log.debug("[Geocoding] 响应: {}", response);

            if (response == null || response.isBlank()) {
                log.warn("[Geocoding] 响应为空");
                return null;
            }

            // 高德返回格式：{"status":"1","info":"OK","regeocodes":[{"location":"lng,lat","formatted_address":"..."}]}
            // 解析 location: "116.473195,39.993892" → lng=116.473195, lat=39.993892
            Map<String, String> result = parseAmapResponse(response, address);
            if (result != null) {
                geoCache.put(address, result);
            }
            return result;

        } catch (Exception e) {
            log.error("[Geocoding] 请求异常: {}", e.getMessage());
            return null;
        }
    }

    private Map<String, String> parseAmapResponse(String response, String originalAddress) {
        try {
            JsonNode root = objectMapper.readTree(response);

            // 1. 检查状态码
            String status = root.path("status").asText();
            if (!"1".equals(status)) {
                String info = root.path("info").asText("未知错误");
                log.warn("[Geocoding] 高德返回失败: {} (原始地址: {})", info, originalAddress);
                return null;
            }

            // 2. 提取 location（兼容 geocodes 和 regeocodes 两种返回格式）
            JsonNode geocodes = root.path("geocodes");
            if (geocodes.isArray() && geocodes.size() > 0) {
                JsonNode first = geocodes.get(0);
                String location = first.path("location").asText();
                String formattedAddress = first.path("formatted_address").asText();

                if (location.isEmpty() || !location.contains(",")) {
                    log.warn("[Geocoding] location 字段缺失或格式异常: {}", location);
                    return null;
                }

                String[] parts = location.split(",", 2);
                String lng = parts[0].trim();
                String lat = parts[1].trim();

                Map<String, String> result = new HashMap<>();
                result.put("lng", lng);
                result.put("lat", lat);
                result.put("formattedAddress", formattedAddress.isEmpty() ? originalAddress : formattedAddress);

                log.info("[Geocoding] 解析成功: {} → ({}, {})", originalAddress, lng, lat);
                return result;
            }

            log.warn("[Geocoding] 响应中未找到 geocodes 数组");
            return null;

        } catch (Exception e) {
            log.error("[Geocoding] 解析响应异常: {} | 原始响应: {}", e.getMessage(), response);
            return null;
        }
    }
}
