package com.example.logisticsbackend.controller;

import com.example.logisticsbackend.common.Result;
import com.example.logisticsbackend.entity.Order;
import com.example.logisticsbackend.entity.SignRecord;
import com.example.logisticsbackend.mapper.OrderMapper;
import com.example.logisticsbackend.mapper.SignRecordMapper;
import com.example.logisticsbackend.service.TrackService;
import com.example.logisticsbackend.entity.DeliveryTrack;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Tag(name = "用户端")
@RestController
@RequestMapping("/user")
public class UserController {

    @Autowired
    private OrderMapper orderMapper;

    @Autowired
    private SignRecordMapper signRecordMapper;

    @Autowired
    private TrackService trackService;

    // 下单频率限制：每个手机号 10 秒内限 1 次
    private final ConcurrentHashMap<String, Long> rateLimit = new ConcurrentHashMap<>();

    /** 生成订单号：EX + yyyyMMdd + 6位随机数 */
    private String generateOrderNo() {
        String datePart = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String randomPart = String.format("%06d", (int)(Math.random() * 1000000));
        return "EX" + datePart + randomPart;
    }

    /** 状态转中文 */
    private String statusText(int status) {
        switch (status) {
            case 0: return "待取件";
            case 1: return "待派单";
            case 2: return "配送中";
            case 3: return "已签收";
            case 4: return "异常";
            default: return "未知";
        }
    }

    /** 下单 */
    @Operation(summary = "用户下单")
    @PostMapping("/order")
    public Result<Map<String, Object>> createOrder(@RequestBody Map<String, String> body) {
        String senderPhone = body.get("senderPhone");
        // 频率限制
        Long lastTime = rateLimit.get(senderPhone);
        long now = System.currentTimeMillis();
        if (lastTime != null && now - lastTime < 10000) {
            return Result.error(429, "操作太频繁，请10秒后再试");
        }
        rateLimit.put(senderPhone, now);

        Order order = new Order();
        order.setOrderNo(generateOrderNo());
        order.setSenderName(body.get("senderName"));
        order.setSenderPhone(senderPhone);
        order.setSenderAddress(body.get("senderAddress"));
        order.setReceiverName(body.get("receiverName"));
        order.setReceiverPhone(body.get("receiverPhone"));
        order.setReceiverAddress(body.get("receiverAddress"));
        order.setGoodsName(body.get("goodsName"));
        order.setStatus(1); // 用户端创建即进入待派单
        order.setCreateTime(LocalDateTime.now());

        orderMapper.insert(order);

        Map<String, Object> data = new HashMap<>();
        data.put("orderNo", order.getOrderNo());
        data.put("status", 1);
        data.put("statusText", "待派单");
        data.put("createTime", order.getCreateTime().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        return Result.success(data);
    }

    /** 按订单号查询 */
    @Operation(summary = "按订单号查询")
    @GetMapping("/order/{orderNo}")
    public Result<Map<String, Object>> getByOrderNo(@PathVariable String orderNo) {
        Order order = orderMapper.selectByOrderNo(orderNo);
        if (order == null) {
            return Result.error(404, "订单不存在");
        }
        Map<String, Object> data = new HashMap<>();
        data.put("id", order.getId());
        data.put("orderNo", order.getOrderNo());
        data.put("senderName", order.getSenderName());
        data.put("senderPhone", order.getSenderPhone());
        data.put("senderAddress", order.getSenderAddress());
        data.put("receiverName", order.getReceiverName());
        data.put("receiverPhone", order.getReceiverPhone());
        data.put("receiverAddress", order.getReceiverAddress());
        data.put("goodsName", order.getGoodsName());
        data.put("status", order.getStatus());
        data.put("statusText", statusText(order.getStatus()));
        data.put("courierName", order.getCourierName());
        data.put("createTime", order.getCreateTime() != null ?
                order.getCreateTime().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")) : null);
        return Result.success(data);
    }

    /** 按手机号查询相关订单 */
    @Operation(summary = "按手机号查订单")
    @GetMapping("/orders/{phone}")
    public Result<List<Map<String, Object>>> getByPhone(@PathVariable String phone) {
        List<Order> orders = orderMapper.selectList(
                new LambdaQueryWrapper<Order>()
                        .eq(Order::getSenderPhone, phone)
                        .or()
                        .eq(Order::getReceiverPhone, phone)
                        .orderByDesc(Order::getCreateTime)
        );
        List<Map<String, Object>> list = new ArrayList<>();
        for (Order o : orders) {
            Map<String, Object> item = new HashMap<>();
            item.put("id", o.getId());
            item.put("orderNo", o.getOrderNo());
            item.put("senderName", o.getSenderName());
            item.put("receiverName", o.getReceiverName());
            item.put("goodsName", o.getGoodsName());
            item.put("status", o.getStatus());
            item.put("statusText", statusText(o.getStatus()));
            item.put("createTime", o.getCreateTime() != null ?
                    o.getCreateTime().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")) : null);
            list.add(item);
        }
        return Result.success(list);
    }

    /** 查询轨迹 */
    @Operation(summary = "查询轨迹")
    @GetMapping("/track/{orderId}")
    public Result<?> getTrack(@PathVariable Long orderId) {
        return trackService.getTrackByOrderId(orderId);
    }

    /** 在线签收 */
    @Operation(summary = "在线签收")
    @PostMapping("/sign")
    public Result<Map<String, Object>> sign(@RequestBody Map<String, Object> body) {
        Long orderId = Long.valueOf(body.get("orderId").toString());
        String signPerson = (String) body.get("signPerson");
        Integer signType = body.get("signType") != null ? Integer.valueOf(body.get("signType").toString()) : 1;

        Order order = orderMapper.selectById(orderId);
        if (order == null) {
            return Result.error(404, "订单不存在");
        }
        if (order.getStatus() != 2) {
            return Result.error(400, "当前订单状态不可签收");
        }

        // 更新订单状态
        order.setStatus(3);
        orderMapper.updateById(order);

        // 插入签收记录
        SignRecord record = new SignRecord();
        record.setOrderId(orderId);
        record.setCourierId(order.getCourierId());
        record.setSignType(signType);
        record.setSignPerson(signPerson);
        record.setSignTime(LocalDateTime.now());
        record.setCreateTime(LocalDateTime.now());
        signRecordMapper.insert(record);

        Map<String, Object> data = new HashMap<>();
        data.put("orderNo", order.getOrderNo());
        data.put("signPerson", signPerson);
        data.put("signTime", record.getSignTime().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        return Result.success(data);
    }
}
