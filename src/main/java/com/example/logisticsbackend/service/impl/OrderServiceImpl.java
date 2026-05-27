package com.example.logisticsbackend.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.logisticsbackend.common.BusinessException;
import com.example.logisticsbackend.dto.OrderCreateRequest;
import com.example.logisticsbackend.dto.OrderUpdateRequest;
import com.example.logisticsbackend.entity.Order;
import com.example.logisticsbackend.mapper.OrderMapper;
import com.example.logisticsbackend.service.GeocodingService;
import com.example.logisticsbackend.service.OrderService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Service
public class OrderServiceImpl implements OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderServiceImpl.class);

    @Autowired
    private OrderMapper orderMapper;

    @Autowired
    private GeocodingService geocodingService;

    @Override
    public Page<Order> list(int pageNum, int pageSize,
                            String orderNo, String receiverName, String receiverPhone,
                            Integer status, String priority, String region) {
        QueryWrapper<Order> wrapper = new QueryWrapper<>();
        if (orderNo != null && !orderNo.isBlank()) {
            wrapper.like("order_no", orderNo);
        }
        if (receiverName != null && !receiverName.isBlank()) {
            wrapper.like("receiver_name", receiverName);
        }
        if (receiverPhone != null && !receiverPhone.isBlank()) {
            wrapper.like("receiver_phone", receiverPhone);
        }
        if (status != null) {
            wrapper.eq("status", status);
        }
        if (priority != null && !priority.isBlank()) {
            wrapper.eq("priority", priority);
        }
        if (region != null && !region.isBlank()) {
            wrapper.like("receiver_address", region);
        }
        wrapper.orderByDesc("create_time");
        return orderMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
    }

    @Override
    public List<Order> listAll() {
        return orderMapper.selectList(
                new QueryWrapper<Order>().orderByDesc("create_time"));
    }

    @Override
    public Order getById(Long id) {
        Order order = orderMapper.selectById(id);
        if (order == null) {
            throw new BusinessException(404, "订单不存在");
        }
        return order;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Order create(OrderCreateRequest request) {
        Order order = new Order();
        order.setSenderName(request.getSenderName());
        order.setSenderPhone(request.getSenderPhone());
        order.setSenderAddress(request.getSenderAddress());
        order.setReceiverName(request.getReceiverName());
        order.setReceiverPhone(request.getReceiverPhone());
        order.setReceiverAddress(request.getReceiverAddress());
        order.setGoodsName(request.getGoodsName());
        order.setPriority(request.getPriority() != null ? request.getPriority() : 0);
        order.setOrderNo("ORD" + System.currentTimeMillis());
        order.setStatus(1);
        order.setCreateTime(LocalDateTime.now());

        doGeocode(order, request.getSenderAddress(), true);
        doGeocode(order, request.getReceiverAddress(), false);

        orderMapper.insert(order);
        return order;
    }

    private void doGeocode(Order order, String address, boolean isSender) {
        if (address == null || address.isBlank()) return;
        try {
            java.util.Map<String, String> geo = geocodingService.geocode(address);
            if (geo != null) {
                String lng = geo.get("lng");
                String lat = geo.get("lat");
                if (lng != null && lat != null) {
                    if (isSender) {
                        order.setSenderLng(Double.parseDouble(lng));
                        order.setSenderLat(Double.parseDouble(lat));
                        log.info("[自动地理编码] 发货地址 {} -> ({}, {})", address, lng, lat);
                    } else {
                        order.setReceiverLng(Double.parseDouble(lng));
                        order.setReceiverLat(Double.parseDouble(lat));
                        log.info("[自动地理编码] 收货地址 {} -> ({}, {})", address, lng, lat);
                    }
                }
            } else {
                log.warn("[自动地理编码] 地址解析失败: {}", address);
            }
        } catch (Exception e) {
            // 坐标缺失不影响订单创建，属于非致命错误
            log.error("[自动地理编码] 异常: address={}, error={}", address, e.getMessage());
        }
    }

    private void validateStatusTransition(Integer from, Integer to) {
        if (from.equals(to)) return;
        boolean valid = switch (from) {
            case 0 -> to == 1 || to == 4;
            case 1 -> to == 2 || to == 4;
            case 2 -> to == 3 || to == 4;
            case 3 -> false;
            case 4 -> false;
            default -> true;
        };
        if (!valid) {
            throw new BusinessException(400,
                String.format("订单状态不允许从 %s 变更为 %s", statusLabel(from), statusLabel(to)));
        }
    }

    private String statusLabel(Integer s) {
        if (s == null) return "未知";
        return switch (s) {
            case 0 -> "待取件";
            case 1 -> "待派单";
            case 2 -> "配送中";
            case 3 -> "已签收";
            case 4 -> "异常";
            default -> "未知(" + s + ")";
        };
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, Order order) {
        Order existing = getById(id);
        if (order.getStatus() != null && !order.getStatus().equals(existing.getStatus())) {
            validateStatusTransition(existing.getStatus(), order.getStatus());
        }
        if (order.getStatus() != null) existing.setStatus(order.getStatus());
        if (order.getCourierId() != null) existing.setCourierId(order.getCourierId());
        if (order.getCourierName() != null) existing.setCourierName(order.getCourierName());
        if (order.getPriority() != null) existing.setPriority(order.getPriority());
        if (order.getSenderLng() != null) existing.setSenderLng(order.getSenderLng());
        if (order.getSenderLat() != null) existing.setSenderLat(order.getSenderLat());
        if (order.getReceiverLng() != null) existing.setReceiverLng(order.getReceiverLng());
        if (order.getReceiverLat() != null) existing.setReceiverLat(order.getReceiverLat());
        if (order.getPickupLng() != null) existing.setPickupLng(order.getPickupLng());
        if (order.getPickupLat() != null) existing.setPickupLat(order.getPickupLat());
        existing.setUpdateTime(LocalDateTime.now());
        orderMapper.updateById(existing);
    }

    @Override
    public void updateFromDto(Long id, OrderUpdateRequest req) {
        Order existing = getById(id);
        if (req.getStatus() != null && !req.getStatus().equals(existing.getStatus())) {
            validateStatusTransition(existing.getStatus(), req.getStatus());
        }
        if (req.getSenderName() != null)         existing.setSenderName(req.getSenderName());
        if (req.getSenderPhone() != null)        existing.setSenderPhone(req.getSenderPhone());
        if (req.getSenderAddress() != null)      existing.setSenderAddress(req.getSenderAddress());
        if (req.getReceiverName() != null)       existing.setReceiverName(req.getReceiverName());
        if (req.getReceiverPhone() != null)      existing.setReceiverPhone(req.getReceiverPhone());
        if (req.getReceiverAddress() != null)    existing.setReceiverAddress(req.getReceiverAddress());
        if (req.getGoodsName() != null)          existing.setGoodsName(req.getGoodsName());
        if (req.getPriority() != null)          existing.setPriority(req.getPriority());
        if (req.getStatus() != null)             existing.setStatus(req.getStatus());
        if (req.getCourierId() != null)         existing.setCourierId(req.getCourierId());
        if (req.getCourierName() != null)        existing.setCourierName(req.getCourierName());
        if (req.getSenderLng() != null)          existing.setSenderLng(req.getSenderLng());
        if (req.getSenderLat() != null)          existing.setSenderLat(req.getSenderLat());
        if (req.getReceiverLng() != null)        existing.setReceiverLng(req.getReceiverLng());
        if (req.getReceiverLat() != null)        existing.setReceiverLat(req.getReceiverLat());
        if (req.getPickupLng() != null)         existing.setPickupLng(req.getPickupLng());
        if (req.getPickupLat() != null)          existing.setPickupLat(req.getPickupLat());
        existing.setUpdateTime(LocalDateTime.now());
        orderMapper.updateById(existing);
    }

    @Override
    public void delete(Long id) {
        getById(id);
        orderMapper.deleteById(id);
    }

    @Override
    public List<Order> getPendingOrders() {
        return orderMapper.selectUnassignedOrders();
    }

    @Override
    public List<Order> getDispatchedOrders() {
        return orderMapper.selectList(
                new QueryWrapper<Order>().eq("status", 2).orderByDesc("create_time"));
    }

    @Override
    public long countByStatusToday(Integer status, String today) {
        QueryWrapper<Order> wrapper = new QueryWrapper<>();
        wrapper.likeRight("create_time", today).eq("status", status);
        return orderMapper.selectCount(wrapper);
    }

    @Override
    public long countByStatusAll(Integer status) {
        QueryWrapper<Order> wrapper = new QueryWrapper<>();
        wrapper.eq("status", status);
        return orderMapper.selectCount(wrapper);
    }

    @Override
    public long countAll() {
        return orderMapper.selectCount(null);
    }

    @Override
    public List<Order> search(String keyword) {
        QueryWrapper<Order> wrapper = new QueryWrapper<>();
        wrapper.like("order_no", keyword)
               .or().like("sender_address", keyword)
               .or().like("receiver_address", keyword)
               .or().like("sender_name", keyword)
               .or().like("receiver_name", keyword)
               .or().like("goods_name", keyword);
        return orderMapper.selectList(wrapper);
    }

    @Override
    public List<Order> getByCourierId(Long courierId) {
        return orderMapper.selectList(
                new QueryWrapper<Order>().eq("courier_id", courierId).orderByDesc("create_time"));
    }

    @Override
    public List<Order> getByCourierIdAndStatus(Long courierId, Integer status) {
        QueryWrapper<Order> w = new QueryWrapper<Order>()
                .eq("courier_id", courierId)
                .orderByDesc("create_time");
        if (status != null) w.eq("status", status);
        return orderMapper.selectList(w);
    }

    @Override
    public boolean geocodeOrder(Order order) {
        boolean changed = false;
        if (order.getSenderLng() == null || order.getSenderLat() == null) {
            if (order.getSenderAddress() != null && !order.getSenderAddress().isBlank()) {
                try {
                    Map<String, String> geo = geocodingService.geocode(order.getSenderAddress());
                    if (geo != null) {
                        order.setSenderLng(Double.parseDouble(geo.get("lng")));
                        order.setSenderLat(Double.parseDouble(geo.get("lat")));
                        log.info("[批量编码] 订单 {} 发货地址 {} -> ({}, {})",
                                order.getId(), order.getSenderAddress(), geo.get("lng"), geo.get("lat"));
                        changed = true;
                    }
                } catch (Exception e) {
                    log.error("[批量编码] 订单 {} 发货地址解析失败: {}", order.getId(), e.getMessage());
                }
            }
        }
        if (order.getReceiverLng() == null || order.getReceiverLat() == null) {
            if (order.getReceiverAddress() != null && !order.getReceiverAddress().isBlank()) {
                try {
                    Map<String, String> geo = geocodingService.geocode(order.getReceiverAddress());
                    if (geo != null) {
                        order.setReceiverLng(Double.parseDouble(geo.get("lng")));
                        order.setReceiverLat(Double.parseDouble(geo.get("lat")));
                        log.info("[批量编码] 订单 {} 收货地址 {} -> ({}, {})",
                                order.getId(), order.getReceiverAddress(), geo.get("lng"), geo.get("lat"));
                        changed = true;
                    }
                } catch (Exception e) {
                    log.error("[批量编码] 订单 {} 收货地址解析失败: {}", order.getId(), e.getMessage());
                }
            }
        }
        if (changed) {
            order.setUpdateTime(LocalDateTime.now());
            orderMapper.updateById(order);
        }
        return changed;
    }

    @Override
    public List<Order> getLatestOrders() {
        QueryWrapper<Order> wrapper = new QueryWrapper<Order>()
                .orderByDesc("create_time")
                .last("LIMIT 10");
        return orderMapper.selectList(wrapper);
    }

    @Override
    public Map<Integer, Long> getTodayHourlyTrend() {
        Map<Integer, Long> result = new java.util.HashMap<>();
        for (int i = 0; i < 24; i++) {
            result.put(i, 0L);
        }
        // SQL GROUP BY 聚合，避免全量查询到内存
        List<Map<String, Object>> rows = orderMapper.countTodayByHour();
        for (Map<String, Object> row : rows) {
            int hour = ((Number) row.get("hourKey")).intValue();
            long count = ((Number) row.get("cnt")).longValue();
            result.put(hour, count);
        }
        return result;
    }

    @Override
    public double getAverageDeliveryMinutes() {
        return 0.0;
    }

    @Override
    public long countByDateAndStatus(LocalDate date, Integer status) {
        String dateStr = date.format(java.time.format.DateTimeFormatter.ISO_LOCAL_DATE);
        QueryWrapper<Order> wrapper = new QueryWrapper<Order>()
                .likeRight("create_time", dateStr)
                .eq("status", status);
        return orderMapper.selectCount(wrapper);
    }

    @Override
    public long countByDate(LocalDate date) {
        String dateStr = date.format(java.time.format.DateTimeFormatter.ISO_LOCAL_DATE);
        QueryWrapper<Order> wrapper = new QueryWrapper<Order>()
                .likeRight("create_time", dateStr);
        return orderMapper.selectCount(wrapper);
    }
}
