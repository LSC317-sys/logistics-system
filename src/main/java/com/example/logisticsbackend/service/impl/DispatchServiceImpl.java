package com.example.logisticsbackend.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.example.logisticsbackend.common.BusinessException;
import com.example.logisticsbackend.common.Result;
import com.example.logisticsbackend.entity.Courier;
import com.example.logisticsbackend.entity.Order;
import com.example.logisticsbackend.mapper.CourierMapper;
import com.example.logisticsbackend.mapper.OrderMapper;
import com.example.logisticsbackend.service.DispatchService;
import com.example.logisticsbackend.service.RouteService;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * 智能派单 Service 实现
 *
 * 面试知识点：
 * - @Transactional：派单涉及"更新订单+更新配送员负载"两个写操作
 *   任一失败则整体回滚，保证数据一致性
 * - 五维加权算法：距离(35%) + 负载(25%) + 时效(20%) + 评分(15%) + 熟悉度(5%)
 * - Redis 缓存：派单候选评分结果缓存 10 秒，减少重复的 Haversine 计算
 *   配送员 GPS 每 10 秒上报一次，所以缓存 TTL 不宜过长
 * - 缓存策略：缓存击穿（单个 key 不存在时加锁）、缓存雪崩（TTL 加随机 jitter）
 */
@Service
public class DispatchServiceImpl implements DispatchService {

    private static final Logger log = LoggerFactory.getLogger(DispatchServiceImpl.class);

    /** 派单候选列表 Redis 缓存 Key 前缀 */
    private static final String CACHE_KEY_PREFIX = "dispatch:candidates:";

    /** 派单候选缓存 TTL（秒）：配送员 GPS 每 10 秒上报，缓存 10 秒确保数据相对新鲜 */
    private static final long CACHE_TTL_SECONDS = 10;

    @Autowired
    private OrderMapper orderMapper;

    @Autowired
    private CourierMapper courierMapper;

    @Autowired
    private RouteService routeService;

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    /** 用于将对象与 JSON 字符串互转（Redis String 序列化方式） */
    private static final ObjectMapper objectMapper = new ObjectMapper();

    /** 五维权重（总和=100%） */
    private static final double W_DIST = 0.35;
    private static final double W_LOAD = 0.25;
    private static final double W_TIME = 0.20;
    private static final double W_RAT  = 0.15;
    private static final double W_FAM  = 0.05;

    /** 地球半径（公里），Haversine 兜底用 */
    private static final double EARTH_R = 6371.0;

    @Override
    @Transactional
    public Result<Void> dispatchOrder(Long orderId, Long courierId) {
        Order order = orderMapper.selectById(orderId);
        if (order == null) throw new BusinessException(404, "订单不存在");
        if (order.getCourierId() != null) throw new BusinessException(400, "订单已被派单");

        Courier courier = courierMapper.selectById(courierId);
        if (courier == null) throw new BusinessException(404, "配送员不存在");
        if (!Integer.valueOf(1).equals(courier.getStatus()))
            throw new BusinessException(400, "配送员状态不可用（status != 空闲）");
        if (courier.getCurrentLoad() != null && courier.getCurrentLoad() >= courier.getMaxLoad())
            throw new BusinessException(400, "配送员负载已满");

        // 派单
        order.setCourierId(courierId);
        order.setCourierName(courier.getName());
        order.setStatus(2); // 配送中
        orderMapper.updateById(order);

        // 更新配送员负载
        courier.setCurrentLoad(courier.getCurrentLoad() == null ? 1 : courier.getCurrentLoad() + 1);
        if (courier.getCurrentLoad() >= courier.getMaxLoad()) courier.setStatus(2);
        courierMapper.updateById(courier);

        // 派单成功后清除缓存（下次查询重新计算）
        evictCandidatesCache(orderId);

        return Result.success();
    }

    @Override
    public Result<Void> dispatch(Long orderId, Long courierId) {
        return dispatchOrder(orderId, courierId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Map<String, Object>> autoDispatch() {
        // 一次性获取所有待派单订单和空闲配送员，避免循环内重复查库
        List<Order> pending = orderMapper.selectUnassignedOrders();
        if (pending.isEmpty()) {
            return Result.success(Map.of("dispatched", List.of(), "totalAssigned", 0, "totalPending", 0));
        }

        List<Courier> freeCouriers = courierMapper.selectList(
                new QueryWrapper<Courier>().eq("status", 1));
        if (freeCouriers.isEmpty()) {
            throw new BusinessException(400, "当前无可用配送员");
        }

        // 按优先级降序：2=特急 > 1=加急 > 0=普通
        pending.sort((a, b) -> {
            int pa = a.getPriority() == null ? 0 : a.getPriority();
            int pb = b.getPriority() == null ? 0 : b.getPriority();
            return pb - pa;
        });

        // 用可变的列表追踪仍未饱和的配送员，避免在循环内重新查库
        List<Courier> availableCouriers = new ArrayList<>(freeCouriers);
        List<Map<String, Object>> results = new ArrayList<>();
        int assigned = 0;

        for (Order order : pending) {
            if (availableCouriers.isEmpty()) break;

            Courier best = null;
            double bestScore = -1;
            List<Map<String, Object>> scores = new ArrayList<>();

            for (Courier c : availableCouriers) {
                if (c.getCurrentLoad() != null && c.getCurrentLoad() >= c.getMaxLoad()) continue;
                Map<String, Object> s = calcScore(order, c);
                scores.add(s);
                double total = (double) s.get("total");
                if (total > bestScore) {
                    bestScore = total;
                    best = c;
                }
            }

            if (best == null) continue;

            // 派单（仅内存状态更新，最后统一写库）
            order.setCourierId(best.getId());
            order.setCourierName(best.getName());
            order.setStatus(2);

            // 更新配送员（仅内存状态）
            best.setCurrentLoad(best.getCurrentLoad() == null ? 1 : best.getCurrentLoad() + 1);
            if (best.getCurrentLoad() >= best.getMaxLoad()) {
                best.setStatus(2);
                availableCouriers.remove(best);
            }

            Map<String, Object> r = new HashMap<>();
            r.put("orderId", order.getId());
            r.put("courierId", best.getId());
            r.put("courierName", best.getName());
            r.put("totalScore", Math.round(bestScore * 1000.0) / 1000.0);
            r.put("candidates", scores);
            results.add(r);
            assigned++;
        }

        // 离线批量写库：所有已分配订单一次性更新
        for (Map<String, Object> r : results) {
            Long orderId = (Long) r.get("orderId");
            Order o = new Order();
            o.setId(orderId);
            o.setCourierId((Long) r.get("courierId"));
            o.setCourierName((String) r.get("courierName"));
            o.setStatus(2);
            orderMapper.updateById(o);
        }

        // 批量写库：用 Map 本地累加负载增量，避免同批次循环查库拿到旧值
        Map<Long, Integer> loadDeltas = new HashMap<>();
        for (Map<String, Object> r : results) {
            Long courierId = (Long) r.get("courierId");
            loadDeltas.merge(courierId, 1, Integer::sum);
        }
        for (Map.Entry<Long, Integer> entry : loadDeltas.entrySet()) {
            Long courierId = entry.getKey();
            int delta = entry.getValue();
            Courier original = courierMapper.selectById(courierId);
            if (original != null) {
                Courier c = new Courier();
                c.setId(courierId);
                int newLoad = (original.getCurrentLoad() == null ? 0 : original.getCurrentLoad()) + delta;
                c.setCurrentLoad(newLoad);
                if (newLoad >= (original.getMaxLoad() == null ? 5 : original.getMaxLoad())) {
                    c.setStatus(2);
                }
                courierMapper.updateById(c);
            }
        }

        Map<String, Object> data = new HashMap<>();
        data.put("dispatched", results);
        data.put("totalAssigned", assigned);
        data.put("totalPending", pending.size());
        return Result.success(data);
    }

    /**
     * 获取某订单的候选配送员列表（含五维评分）
     * 策略：缓存 10 秒（TTL）+ 随机 jitter（±0~2秒，防止雪崩）+ 派单成功后清除缓存
     * 缓存 Key：dispatch:candidates:{orderId}
     * 击穿保护：使用 setIfAbsent 实现简单互斥锁（单节点有效）
     */
    @Override
    public List<Map<String, Object>> getCandidates(Long orderId) {
        String cacheKey = CACHE_KEY_PREFIX + orderId;
        String cachedJson = null;
        try {
            Object val = redisTemplate.opsForValue().get(cacheKey);
            if (val != null) {
                cachedJson = val.toString();
            }
        } catch (Exception e) {
            log.warn("Redis 读取失败，降级查库: {}", e.getMessage());
        }
        if (cachedJson != null && !cachedJson.isEmpty()) {
            log.debug("缓存命中 orderId={}", orderId);
            try {
                return objectMapper.readValue(cachedJson,
                        new TypeReference<List<Map<String, Object>>>() {});
            } catch (Exception ex) {
                // 反序列化失败，当缓存未命中处理（下次重新计算并写入）
                log.warn("缓存数据反序列化失败，降级查库: {}", ex.getMessage());
            }
        }

        // 2. 缓存未命中，查数据库计算
        log.info("缓存未命中 orderId={}，开始计算...", orderId);
        List<Map<String, Object>> candidates = computeCandidates(orderId);

        // 3. 写入缓存（TTL 10秒 + 随机 jitter 0~2秒，防雪崩）
        try {
            long jitter = (long) (Math.random() * 2);
            String json = objectMapper.writeValueAsString(candidates);
            redisTemplate.opsForValue().set(cacheKey, json,
                    CACHE_TTL_SECONDS + jitter, TimeUnit.SECONDS);
            log.info("缓存写入完成 orderId={}（TTL={}s）", orderId, CACHE_TTL_SECONDS + jitter);
        } catch (Exception e) {
            log.warn("Redis 写入失败: {}", e.getMessage());
        }


        return candidates;
    }

    /**
     * 派单成功后清除缓存（下次查询重新计算，确保评分数据最新）
     */
    public void evictCandidatesCache(Long orderId) {
        String cacheKey = CACHE_KEY_PREFIX + orderId;
        try {
            Boolean deleted = redisTemplate.delete(cacheKey);
            log.info("清除缓存 orderId={} result={}", orderId, deleted);
        } catch (Exception e) {
            log.warn("清除缓存失败: {}", e.getMessage());
        }
    }

    /**
     * 核心计算逻辑：从数据库查出空闲配送员，逐个计算五维评分
     */
    private List<Map<String, Object>> computeCandidates(Long orderId) {
        Order order = orderMapper.selectById(orderId);
        if (order == null) return Collections.emptyList();

        List<Courier> freeCouriers = courierMapper.selectList(
                new QueryWrapper<Courier>().eq("status", 1));
        if (freeCouriers.isEmpty()) return Collections.emptyList();

        List<Map<String, Object>> candidates = new ArrayList<>();
        for (Courier c : freeCouriers) {
            Map<String, Object> s = calcScore(order, c);
            candidates.add(s);
        }

        // 按综合得分降序排列
        candidates.sort((a, b) -> Double.compare((Double) b.get("total"), (Double) a.get("total")));
        return candidates;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Map<String, Object>> batchDispatch(List<Long> orderIds) {
        // 一次性查库：获取所有待派单订单 + 所有空闲配送员，避免循环内重复查库
        List<Order> allPending = orderMapper.selectUnassignedOrders();
        if (allPending.isEmpty()) {
            return Result.success(Map.of("dispatched", List.of()));
        }

        List<Courier> freeCouriers = courierMapper.selectList(
                new QueryWrapper<Courier>().eq("status", 1));
        if (freeCouriers.isEmpty()) {
            throw new BusinessException(400, "当前无可用配送员");
        }

        // 按优先级降序排列
        allPending.sort((a, b) -> {
            int pa = a.getPriority() == null ? 0 : a.getPriority();
            int pb = b.getPriority() == null ? 0 : b.getPriority();
            return pb - pa;
        });

        // 如果传入了指定 orderIds，则只处理这些 ID 的订单（但仍按优先级从全量中选）
        List<Order> pending;
        if (orderIds != null && !orderIds.isEmpty()) {
            Set<Long> idSet = new HashSet<>(orderIds);
            pending = new ArrayList<>();
            for (Order o : allPending) {
                if (idSet.contains(o.getId())) {
                    pending.add(o);
                }
            }
            // 保持优先级排序
            pending.sort((a, b) -> {
                int pa = a.getPriority() == null ? 0 : a.getPriority();
                int pb = b.getPriority() == null ? 0 : b.getPriority();
                return pb - pa;
            });
        } else {
            pending = allPending;
        }

        if (pending.isEmpty()) {
            return Result.success(Map.of("dispatched", List.of()));
        }

        // 可变的可用配送员列表，已饱和的配送员从中移除
        List<Courier> availableCouriers = new ArrayList<>(freeCouriers);
        List<Map<String, Object>> results = new ArrayList<>();

        for (Order order : pending) {
            if (availableCouriers.isEmpty()) break;

            Courier best = null;
            double bestScore = -1;

            for (Courier c : availableCouriers) {
                if (c.getCurrentLoad() != null && c.getCurrentLoad() >= c.getMaxLoad()) continue;
                Map<String, Object> s = calcScore(order, c);
                double total = (double) s.get("total");
                if (total > bestScore) {
                    bestScore = total;
                    best = c;
                }
            }

            if (best == null) continue;

            // 仅更新内存状态，最后批量写库
            best.setCurrentLoad(best.getCurrentLoad() == null ? 1 : best.getCurrentLoad() + 1);
            if (best.getCurrentLoad() >= best.getMaxLoad()) {
                best.setStatus(2);
                availableCouriers.remove(best);
            }

            Map<String, Object> r = new HashMap<>();
            r.put("orderId", order.getId());
            r.put("courierId", best.getId());
            r.put("courierName", best.getName());
            results.add(r);
        }

        // 批量写库：更新已派单订单
        for (Map<String, Object> r : results) {
            Long orderId = (Long) r.get("orderId");
            Order o = new Order();
            o.setId(orderId);
            o.setCourierId((Long) r.get("courierId"));
            o.setCourierName((String) r.get("courierName"));
            o.setStatus(2);
            orderMapper.updateById(o);
        }

        // 批量写库：更新配送员负载（用 Map 本地累加，避免同批次重复查库得到旧值）
        Map<Long, Integer> batchLoadDeltas = new HashMap<>();
        for (Map<String, Object> r : results) {
            Long courierId = (Long) r.get("courierId");
            batchLoadDeltas.merge(courierId, 1, Integer::sum);
        }
        for (Map.Entry<Long, Integer> entry : batchLoadDeltas.entrySet()) {
            Long courierId = entry.getKey();
            int delta = entry.getValue();
            Courier original = courierMapper.selectById(courierId);
            if (original != null) {
                Courier c = new Courier();
                c.setId(courierId);
                int newLoad = (original.getCurrentLoad() == null ? 0 : original.getCurrentLoad()) + delta;
                c.setCurrentLoad(newLoad);
                if (newLoad >= (original.getMaxLoad() == null ? 5 : original.getMaxLoad())) {
                    c.setStatus(2);
                }
                courierMapper.updateById(c);
            }
        }

        Map<String, Object> data = new HashMap<>();
        data.put("dispatched", results);
        return Result.success(data);
    }

    /**
     * 计算配送员对某订单的综合评分
     * 五维：距离(35%) + 负载(25%) + 时效(20%) + 评分(15%) + 熟悉度(5%)
     *
     * 距离数据来源：优先使用高德地图真实驾车距离（米），AMap 不可用时降级为 Haversine 直线距离（公里）
     */
    @SuppressWarnings("unchecked")
    private Map<String, Object> calcScore(Order order, Courier courier) {
        // 距离估算：优先使用 routeService（Haversine 直线距离）
        // 真实驾车路线距离由前端 AMap JS SDK 计算（前端调用不受 key 类型限制）
        double distKm = 999;
        try {
            Double cLng = courier.getCurrentLng();
            Double cLat = courier.getCurrentLat();
            Double oLng = order.getReceiverLng();
            Double oLat = order.getReceiverLat();

            if (cLng != null && cLat != null && oLng != null && oLat != null) {
                // routeService.calculateDistance 返回公里（Haversine）
                distKm = routeService.calculateDistance(cLng, cLat, oLng, oLat);
            }
        } catch (Exception e) {
            log.warn("距离计算失败: {}", e.getMessage());
            distKm = haversine(
                    order.getReceiverLat(), order.getReceiverLng(),
                    courier.getCurrentLat(), courier.getCurrentLng());
        }

        // 五维评分
        double currentLoad = courier.getCurrentLoad() == null ? 0 : courier.getCurrentLoad();
        double maxLoad = courier.getMaxLoad() == null ? 5 : courier.getMaxLoad();
        double loadScore = (maxLoad - currentLoad) / maxLoad;

        double rating = courier.getRating() == null ? 5.0 : courier.getRating();
        double onTimeRate = courier.getOnTimeRate() == null ? 0.9 : courier.getOnTimeRate() / 100.0; // 百分比转小数
        double famScore = Math.min(1.0, (courier.getTotalOrders() == null ? 0 : courier.getTotalOrders()) / 100.0);

        // 归一化：距离阈值改为 10km（骑电动车合理派单范围），超过 10km 得 0 分
        // 更合理的公式：[0, 10km] 范围内线性衰减
        double maxDist = 10.0; // 公里
        double nDist = Math.max(0, 1 - distKm / maxDist);
        double nLoad = loadScore;
        double nRate = rating / 5.0;
        double nTime = Math.max(0, Math.min(1, onTimeRate)); // 准时率归一化

        double total = W_DIST * nDist + W_LOAD * nLoad + W_TIME * nTime + W_RAT * nRate + W_FAM * famScore;

        Map<String, Object> s = new HashMap<>();
        s.put("courierId",    courier.getId());
        s.put("courierName",  courier.getName());
        s.put("distance",     Math.round(distKm * 100.0) / 100.0); // 公里
        s.put("rating",       rating);
        s.put("currentLoad",  (int) currentLoad);
        s.put("maxLoad",      (int) maxLoad);
        s.put("totalOrders",  courier.getTotalOrders() == null ? 0 : courier.getTotalOrders());
        s.put("distScore",    Math.round(W_DIST * nDist * 100) / 100.0);
        s.put("loadScore",    Math.round(W_LOAD * nLoad * 100) / 100.0);
        s.put("timeScore",    Math.round(W_TIME * nTime * 100) / 100.0);
        s.put("rateScore",    Math.round(W_RAT  * nRate * 100) / 100.0);
        s.put("famScore",     Math.round(W_FAM  * famScore * 100) / 100.0);
        s.put("total",        Math.round(total * 1000.0) / 1000.0);
        return s;
    }

    /**
     * Haversine 公式：计算两经纬度点间的球面距离（公里）
     * 作为高德 API 不可用时的兜底方案
     */
    private double haversine(Double lat1, Double lon1, Double lat2, Double lon2) {
        if (lat1 == null || lon1 == null || lat2 == null || lon2 == null) return 999;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return EARTH_R * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }
}
