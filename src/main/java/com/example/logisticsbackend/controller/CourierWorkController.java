package com.example.logisticsbackend.controller;

import com.example.logisticsbackend.common.JwtUtil;
import com.example.logisticsbackend.common.Result;
import com.example.logisticsbackend.entity.Courier;
import com.example.logisticsbackend.entity.Order;
import com.example.logisticsbackend.service.CourierService;
import com.example.logisticsbackend.service.OrderService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;

import jakarta.servlet.http.HttpServletRequest;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 配送员工作台 Controller
 *
 * 面试知识点：
 * - 配送员角色专用接口，与管理员接口分离
 * - JWT Token 通过请求头解析，不依赖 session
 * - 配送员只能操作自己关联的订单（security check）
 * - 所有数据库操作走 Service 层，Controller 不直接注入 Mapper
 * - CORS 由 WebMvcConfig 全局配置
 */
@Tag(name = "配送员工作台")
@RestController
@RequestMapping("/courier/work/")
public class CourierWorkController {

    @Autowired
    private CourierService courierService;

    @Autowired
    private OrderService orderService;

    private Long getCurrentUserId(HttpServletRequest request) {
        String auth = request.getHeader("Authorization");
        if (auth != null && auth.startsWith("Bearer ")) {
            return JwtUtil.getUserId(auth.substring(7));
        }
        return null;
    }

    /** 工作台概览统计 */
    @Operation(summary = "工作台概览")
    @GetMapping("/overview")
    public Result<Map<String, Object>> overview(HttpServletRequest request) {
        Long userId = getCurrentUserId(request);
        if (userId == null) return Result.error(401, "未登录");

        Courier courier = courierService.getByUserId(userId);
        if (courier == null) return Result.error(403, "您不是配送员账号");

        List<Order> orders = orderService.getByCourierId(courier.getId());

        int total = 0, pending = 0, delivering = 0, done = 0, ex = 0;
        for (Order o : orders) {
            switch (o.getStatus() != null ? o.getStatus() : 0) {
                case 1: pending++; break;
                case 2: delivering++; break;
                case 3: done++; break;
                case 4: ex++; break;
            }
            total++;
        }

        Map<String, Object> data = new HashMap<>();
        data.put("courier", courier);
        data.put("totalTasks", total);
        data.put("pendingPickup", pending);
        data.put("delivering", delivering);
        data.put("completed", done);
        data.put("exceptionCount", ex);
        return Result.success(data);
    }

    /** 配送员任务列表 */
    @Operation(summary = "任务列表")
    @GetMapping("/tasks")
    public Result<List<Order>> tasks(
            @RequestParam(required = false) Integer status,
            HttpServletRequest request) {
        Long userId = getCurrentUserId(request);
        if (userId == null) return Result.error(401, "未登录");

        Courier courier = courierService.getByUserId(userId);
        if (courier == null) return Result.error(403, "您不是配送员账号");

        return Result.success(orderService.getByCourierIdAndStatus(courier.getId(), status));
    }

    /** 更新任务状态（取件出发、签收等） */
    @Operation(summary = "更新任务状态")
    @PutMapping("/tasks/{orderId}/status")
    public Result<Void> updateStatus(
            @PathVariable Long orderId,
            @RequestBody Map<String, Integer> body,
            HttpServletRequest request) {
        Long userId = getCurrentUserId(request);
        if (userId == null) return Result.error(401, "未登录");

        Courier courier = courierService.getByUserId(userId);
        if (courier == null) return Result.error(403, "您不是配送员账号");

        Order order = orderService.getById(orderId);
        if (!courier.getId().equals(order.getCourierId()))
            return Result.error(403, "只能操作分配给自己的订单");

        Integer s = body.get("status");
        // 状态机校验：走 OrderService 保证一致性
        Order updateOrder = new Order();
        updateOrder.setStatus(s);
        orderService.update(orderId, updateOrder);

        // 取件出发 → 配送员状态改为配送中
        if (s == 2) {
            courierService.updateStatus(courier.getId(), 2);
        }
        // 签收完成 → 更新配送员统计，状态改回空闲
        if (s == 3) {
            courier.setTotalOrders(courier.getTotalOrders() == null ? 1 : courier.getTotalOrders() + 1);
            courier.setCurrentLoad(courier.getCurrentLoad() == null ? 0 : Math.max(0, courier.getCurrentLoad() - 1));
            if (courier.getCurrentLoad() <= 0) {
                courierService.updateStatus(courier.getId(), 1); // 改回空闲
            } else {
                courierService.update(courier.getId(), courier);
            }
        }

        return Result.success();
    }

    /**
     * GPS 位置上报（走 CourierService → 有 WebSocket 广播给管理员）
     *
     * 注意：/courier/work/location 是配送员端专用接口（需登录）。
     * 对比 CourierController 的 /couriers/{id}/location（管理员专用）。
     * 两者最终都走 CourierService.updateLocation()，保证 GPS 变更能广播给管理员。
     */
    @Operation(summary = "上报位置")
    @PutMapping("/location")
    public Result<Void> updateLocation(
            @RequestBody Map<String, Double> body,
            HttpServletRequest request) {
        Long userId = getCurrentUserId(request);
        if (userId == null) return Result.error(401, "未登录");

        Courier courier = courierService.getByUserId(userId);
        if (courier == null) return Result.error(403, "您不是配送员账号");

        // 走 Service 层 → 自动 WebSocket 广播给管理员
        courierService.updateLocation(courier.getId(), body.get("lat"), body.get("lng"));
        return Result.success();
    }
}
