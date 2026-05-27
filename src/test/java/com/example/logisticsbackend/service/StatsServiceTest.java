
package com.example.logisticsbackend.service;

import com.example.logisticsbackend.service.impl.StatsServiceImpl;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StatsServiceTest {

    @Mock
    private OrderService orderService;

    @Mock
    private CourierService courierService;

    @Mock
    private RedisTemplate<String, Object> redisTemplate;

    @Mock
    private ValueOperations<String, Object> valueOps;

    @InjectMocks
    private StatsServiceImpl statsService;

    @Nested
    @DisplayName("数据概览 - getOverview")
    class OverviewTests {

        @Test
        @DisplayName("无缓存时应计算并缓存数据")
        void getOverview_NoCache_ComputesAndCaches() {
            when(redisTemplate.opsForValue()).thenReturn(valueOps);

            // Redis 无缓存
            when(valueOps.get("stats:overview")).thenReturn(null);

            // mock 查询数据
            when(orderService.countAll()).thenReturn(100L);
            when(orderService.countByStatusToday(eq(1), anyString())).thenReturn(10L);
            when(orderService.countByStatusToday(eq(2), anyString())).thenReturn(20L);
            when(orderService.countByStatusToday(eq(3), anyString())).thenReturn(30L);
            when(orderService.countByStatusToday(eq(4), anyString())).thenReturn(5L);
            when(orderService.countByStatusAll(1)).thenReturn(30L);
            when(orderService.countByStatusAll(2)).thenReturn(40L);
            when(orderService.countByStatusAll(3)).thenReturn(80L);
            when(orderService.countByStatusAll(4)).thenReturn(10L);
            when(courierService.countOnline()).thenReturn(15L);
            when(courierService.countFree()).thenReturn(8L);

            Map<String, Object> result = statsService.getOverview();

            assertNotNull(result);
            assertEquals(100L, result.get("allTotal"));
            assertEquals(15L, result.get("onlineCouriers"));
            assertEquals(8L, result.get("freeCouriers"));
            assertNotNull(result.get("todaySignRate"));
            assertNotNull(result.get("allSignRate"));

            // 验证写入缓存
            verify(valueOps).set(eq("stats:overview"), any(), anyLong(), eq(TimeUnit.SECONDS));
        }

        @Test
        @DisplayName("有缓存时应直接返回缓存数据")
        void getOverview_HasCache_ReturnsCached() {
            Map<String, Object> cached = new HashMap<>();
            cached.put("allTotal", 200L);

            when(redisTemplate.opsForValue()).thenReturn(valueOps);
            when(valueOps.get("stats:overview")).thenReturn(cached);

            Map<String, Object> result = statsService.getOverview();

            assertEquals(200L, result.get("allTotal"));
            // 不应该再次查询数据库
            verify(orderService, never()).countAll();
        }
    }

    @Nested
    @DisplayName("趋势数据 - getTrend")
    class TrendTests {

        @Test
        @DisplayName("无缓存时应计算并缓存趋势数据")
        void getTrend_NoCache_ComputesAndCaches() {
            when(redisTemplate.opsForValue()).thenReturn(valueOps);
            when(valueOps.get("stats:trend")).thenReturn(null);

            Map<Integer, Long> hourly = new HashMap<>();
            hourly.put(9, 5L);
            hourly.put(10, 8L);
            hourly.put(11, 12L);
            when(orderService.getTodayHourlyTrend()).thenReturn(hourly);

            Map<String, Object> result = statsService.getTrend();

            assertNotNull(result);
            assertNotNull(result.get("hours"));
            assertNotNull(result.get("counts"));

            verify(valueOps).set(eq("stats:trend"), any(), anyLong(), eq(TimeUnit.SECONDS));
        }
    }
}
