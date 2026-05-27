package com.example.logisticsbackend.service.impl;

import com.example.logisticsbackend.service.CourierService;
import com.example.logisticsbackend.service.OrderService;
import com.example.logisticsbackend.service.StatsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import jakarta.annotation.Resource;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Service
public class StatsServiceImpl implements StatsService {

    private static final String CACHE_KEY_OVERVIEW = "stats:overview";
    private static final String CACHE_KEY_TREND = "stats:trend";
    private static final long CACHE_TTL = 30;

    @Autowired
    private OrderService orderService;

    @Autowired
    private CourierService courierService;

    @Resource
    private RedisTemplate<String, Object> redisTemplate;

    @Override
    public Map<String, Object> getOverview() {
        Map<String, Object> cached = (Map<String, Object>) redisTemplate.opsForValue().get(CACHE_KEY_OVERVIEW);
        if (cached != null) {
            return cached;
        }
        Map<String, Object> data = computeOverview();
        long ttl = CACHE_TTL + (long)(Math.random() * 10);
        redisTemplate.opsForValue().set(CACHE_KEY_OVERVIEW, data, ttl, TimeUnit.SECONDS);
        return data;
    }

    @Override
    public Map<String, Object> getTrend() {
        Map<String, Object> cached = (Map<String, Object>) redisTemplate.opsForValue().get(CACHE_KEY_TREND);
        if (cached != null) {
            return cached;
        }
        Map<String, Object> data = computeTrend();
        long ttl = CACHE_TTL + (long)(Math.random() * 10);
        redisTemplate.opsForValue().set(CACHE_KEY_TREND, data, ttl, TimeUnit.SECONDS);
        return data;
    }

    private Map<String, Object> computeOverview() {
        Map<String, Object> data = new HashMap<>();
        String today = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE);

        // 优化：先查一次全量，减少重复 countAll()
        long allTotal = orderService.countAll();

        Long todayPending    = orderService.countByStatusToday(1, today);
        Long todayDelivering = orderService.countByStatusToday(2, today);
        Long todaySigned     = orderService.countByStatusToday(3, today);
        Long todayException  = orderService.countByStatusToday(4, today);

        long todayTotal = todayPending + todayDelivering + todaySigned + todayException;
        data.put("todayTotal", todayTotal);
        data.put("todayPending", todayPending);
        data.put("todayDelivering", todayDelivering);
        data.put("todaySigned", todaySigned);
        data.put("todayException", todayException);

        Long allPending    = orderService.countByStatusAll(1);
        Long allDelivering = orderService.countByStatusAll(2);
        Long allSigned     = orderService.countByStatusAll(3);
        Long allException  = orderService.countByStatusAll(4);

        data.put("allTotal", allTotal);
        data.put("allPending", allPending);
        data.put("allDelivering", allDelivering);
        data.put("allSigned", allSigned);
        data.put("allException", allException);

        data.put("onlineCouriers", courierService.countOnline());
        data.put("freeCouriers", courierService.countFree());

        double todaySignRate = todayTotal > 0
                ? Math.round(todaySigned * 100.0 / todayTotal * 10) / 10.0 : 0.0;
        data.put("todaySignRate", todaySignRate);

        double allSignRate = allTotal > 0
                ? Math.round(allSigned * 100.0 / allTotal * 10) / 10.0 : 0.0;
        data.put("allSignRate", allSignRate);

        return data;
    }

    private Map<String, Object> computeTrend() {
        Map<Integer, Long> hourlyData = orderService.getTodayHourlyTrend();
        Map<String, Object> result = new HashMap<>();
        result.put("hours", hourlyData.keySet());
        result.put("counts", hourlyData.values());
        return result;
    }
}
