package com.example.logisticsbackend.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.logisticsbackend.common.BusinessException;
import com.example.logisticsbackend.common.Result;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.example.logisticsbackend.entity.Courier;
import com.example.logisticsbackend.entity.DeliveryTrack;
import com.example.logisticsbackend.entity.Order;
import com.example.logisticsbackend.entity.User;
import com.example.logisticsbackend.mapper.CourierMapper;
import com.example.logisticsbackend.mapper.DeliveryTrackMapper;
import com.example.logisticsbackend.mapper.OrderMapper;
import com.example.logisticsbackend.mapper.UserMapper;
import com.example.logisticsbackend.service.CourierService;
import com.example.logisticsbackend.websocket.LogisticsWebSocketHandler;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Service
public class CourierServiceImpl implements CourierService {

    private static final Logger log = LoggerFactory.getLogger(CourierServiceImpl.class);

    @Autowired
    private CourierMapper courierMapper;

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private LogisticsWebSocketHandler webSocketHandler;

    @Autowired
    private DeliveryTrackMapper deliveryTrackMapper;

    @Autowired
    private OrderMapper orderMapper;

    @Autowired
    private StringRedisTemplate stringRedisTemplate;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private static final String GPS_KEY_PREFIX = "courier:gps:";
    private static final long GPS_TTL_SECONDS = 60;

    // ==================== CRUD 基本方法 ====================

    @Override
    public List<Courier> listAll() {
        List<Courier> list = courierMapper.selectList(
                new QueryWrapper<Courier>().orderByDesc("create_time"));
        for (Courier courier : list) {
            safeEnrich(courier);
        }
        return list;
    }

    @Override
    public Page<Courier> list(int pageNum, int pageSize, String keyword, Integer status) {
        QueryWrapper<Courier> wrapper = new QueryWrapper<>();
        if (keyword != null && !keyword.isBlank()) {
            wrapper.and(w -> w
                    .like("name", keyword)
                    .or()
                    .like("phone", keyword));
        }
        if (status != null) {
            wrapper.eq("status", status);
        }
        wrapper.orderByDesc("create_time");
        Page<Courier> page = courierMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
        for (Courier courier : page.getRecords()) {
            safeEnrich(courier);
        }
        return page;
    }

    @Override
    public Courier getById(Long id) {
        Courier courier = courierMapper.selectById(id);
        if (courier == null) {
            throw new BusinessException(404, "配送员不存在");
        }
        safeEnrich(courier);
        return courier;
    }

    @Override
    public Courier getByUserId(Long userId) {
        Courier courier = courierMapper.selectOne(
                new QueryWrapper<Courier>().eq("user_id", userId));
        if (courier != null) {
            safeEnrich(courier);
        }
        return courier;
    }

    @Override
    public Courier create(Courier courier) {
        courierMapper.insert(courier);
        return courier;
    }

    /**
     * 安全填充配送员关联字段，单条异常不影响整体列表返回。
     */
    private void safeEnrich(Courier courier) {
        try {
            enrichCourier(courier);
        } catch (Exception e) {
            // 单条填充失败不影响其他记录，仅日志记录
            log.error("enrichCourier failed for courier id={}: {}", courier.getId(), e.getMessage());
        }
    }

    /**
     * 填充配送员的关联字段（供前端使用）：
     * - username / realName：从 t_user 表 JOIN
     * - totalDeliveryCount：映射 totalOrders
     * - lastActiveTime：优先 locationTime，否则用 updateTime
     * - todayDeliveryCount：暂设为 0（需关联 t_order 按日统计，后续迭代补充）
     */
    private void enrichCourier(Courier courier) {
        if (courier.getUserId() != null) {
            User user = userMapper.selectById(courier.getUserId());
            if (user != null) {
                courier.setUsername(user.getUsername());
                courier.setRealName(user.getRealName());
            }
        }
        // fallback：无 user 关联时用 t_courier.name 作为姓名
        if (courier.getRealName() == null) {
            courier.setRealName(courier.getName());
        }
        courier.setTotalDeliveryCount(courier.getTotalOrders());
        courier.setLastActiveTime(
                courier.getLocationTime() != null ? courier.getLocationTime() : courier.getUpdateTime());
        courier.setTodayDeliveryCount(courier.getTodayDeliveryCount() != null
                ? courier.getTodayDeliveryCount() : 0);
    }

    @Override
    public void update(Long id, Courier courier) {
        getById(id);
        courier.setId(id);
        courierMapper.updateById(courier);
    }

    @Override
    public void delete(Long id) {
        getById(id);
        courierMapper.deleteById(id);
    }

    @Override
    public List<Courier> getFreeCouriers() {
        return courierMapper.selectList(
                new QueryWrapper<Courier>()
                        .eq("status", 1)
                        .orderByAsc("current_load"));
    }

    // ==================== 配送员状态更新 ====================

    @Override
    public void updateStatus(Long id, Integer status) {
        Courier courier = courierMapper.selectById(id);
        if (courier == null) {
            throw new BusinessException(404, "配送员不存在");
        }
        courier.setStatus(status);
        courierMapper.updateById(courier);
    }

    @Override
    public long countOnline() {
        return courierMapper.selectCount(
                new QueryWrapper<Courier>().in("status", 1, 2));
    }

    @Override
    public long countFree() {
        return courierMapper.selectCount(
                new QueryWrapper<Courier>().eq("status", 1));
    }

    // ==================== GPS 位置上报 ====================

    @Override
    public Result<Void> updateLocation(Long id, Double lat, Double lng) {
        if (lat == null || lng == null) {
            return Result.error("经纬度不能为空");
        }

        // 1. 写入 Redis 缓存（TTL 60 秒）
        String key = GPS_KEY_PREFIX + id;
        try {
            Map<String, Object> gpsData = Map.of(
                    "latitude", lat,
                    "longitude", lng,
                    "time", LocalDateTime.now().toString()
            );
            stringRedisTemplate.opsForValue().set(key, objectMapper.writeValueAsString(gpsData),
                    GPS_TTL_SECONDS, TimeUnit.SECONDS);
        } catch (JsonProcessingException e) {
            return Result.error("GPS 数据序列化失败");
        }

        // 2. 写入轨迹表 t_delivery_track（关键修复：之前只写缓存，导致 Track.vue 查不到数据）
        try {
            DeliveryTrack track = new DeliveryTrack();
            track.setCourierId(id);
            QueryWrapper<Order> orderQw = new QueryWrapper<>();
            orderQw.eq("courier_id", id).eq("status", 2).orderByDesc("create_time").last("limit 1");
            Order currentOrder = orderMapper.selectOne(orderQw);
            if (currentOrder != null) {
                track.setOrderId(currentOrder.getId());
            }
            track.setLongitude(lng);
            track.setLatitude(lat);
            track.setLocationTime(LocalDateTime.now().toString().replace("T", " "));
            deliveryTrackMapper.insert(track);
        } catch (Exception e) {
            System.err.println("写入轨迹表失败: " + e.getMessage());
        }

        // 3. WebSocket 广播实时位置给管理员 Track 页面
        Map<String, Object> locationMsg = Map.of(
                "type", "location",
                "courierId", String.valueOf(id),
                "latitude", lat,
                "longitude", lng,
                "time", LocalDateTime.now().toString()
        );
        webSocketHandler.broadcast(locationMsg);

        return Result.success(null);
    }

    /**
     * 从 Redis 读取 GPS 缓存数据（供读取时查询，有则用缓存，无则查库）
     */
    public Map<String, Object> getGpsFromCache(Long id) {
        String key = GPS_KEY_PREFIX + id;
        String json = stringRedisTemplate.opsForValue().get(key);
        if (json == null) {
            return null;
        }
        try {
            return objectMapper.readValue(json, Map.class);
        } catch (JsonProcessingException e) {
            return null;
        }
    }
}
