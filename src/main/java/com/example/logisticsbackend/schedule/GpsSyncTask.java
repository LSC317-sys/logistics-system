package com.example.logisticsbackend.schedule;

import com.example.logisticsbackend.entity.Courier;
import com.example.logisticsbackend.mapper.CourierMapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * GPS 缓存定时落库任务
 *
 * 每 30 秒将 Redis 中的 GPS 数据批量写入 MySQL courier 表
 * 避免前端高频上报（每 10 秒）导致频繁写库
 */
@Component
public class GpsSyncTask {

    private static final Logger log = LoggerFactory.getLogger(GpsSyncTask.class);
    private static final String GPS_KEY_PATTERN = "courier:gps:*";

    @Autowired
    private StringRedisTemplate stringRedisTemplate;

    @Autowired
    private CourierMapper courierMapper;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Scheduled(fixedDelay = 30000)
    public void syncGpsToDatabase() {
        Set<String> keys = stringRedisTemplate.keys(GPS_KEY_PATTERN);
        if (keys == null || keys.isEmpty()) {
            return;
        }

        List<Courier> batchUpdate = new ArrayList<>();
        for (String key : keys) {
            String json = stringRedisTemplate.opsForValue().get(key);
            if (json == null) {
                continue;
            }
            try {
                Map<String, Object> gpsData = objectMapper.readValue(json,
                        new TypeReference<Map<String, Object>>() {});
                Double lat = toDouble(gpsData.get("latitude"));
                Double lng = toDouble(gpsData.get("longitude"));
                if (lat == null || lng == null) {
                    continue;
                }

                // 从 key "courier:gps:{id}" 中提取配送员 ID
                Long courierId = Long.parseLong(key.substring("courier:gps:".length()));

                Courier courier = new Courier();
                courier.setId(courierId);
                courier.setCurrentLat(lat);
                courier.setCurrentLng(lng);
                courier.setLocationTime(LocalDateTime.now());
                batchUpdate.add(courier);
            } catch (Exception e) {
                log.warn("[GPS同步] 解析 Redis GPS 数据失败, key={}, err={}", key, e.getMessage());
            }
        }

        if (batchUpdate.isEmpty()) {
            return;
        }

        // 批量更新到数据库
        long start = System.currentTimeMillis();
        for (Courier courier : batchUpdate) {
            courierMapper.updateById(courier);
        }
        long elapsed = System.currentTimeMillis() - start;
        log.info("[GPS同步] 批量落库完成, 共 {} 条, 耗时 {}ms", batchUpdate.size(), elapsed);
    }

    private Double toDouble(Object val) {
        if (val == null) return null;
        if (val instanceof Number) return ((Number) val).doubleValue();
        try {
            return Double.parseDouble(val.toString());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
