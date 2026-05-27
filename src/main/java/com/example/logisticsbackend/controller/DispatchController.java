package com.example.logisticsbackend.controller;

import com.example.logisticsbackend.common.IdempotentUtil;
import com.example.logisticsbackend.common.Result;
import com.example.logisticsbackend.entity.Order;
import com.example.logisticsbackend.service.DispatchService;
import com.example.logisticsbackend.service.OrderService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.constraints.NotNull;

import java.util.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.validation.annotation.Validated;

/**
 * 派单 Controller
 */
@Tag(name = "智能派单")
@RestController
@RequestMapping("/dispatch")
@Validated
public class DispatchController {

    private static final Logger log = LoggerFactory.getLogger(DispatchController.class);

    @Autowired
    private DispatchService dispatchService;

    @Autowired
    private OrderService orderService;

    @Autowired
    private IdempotentUtil idempotentUtil;

    @Operation(summary = "派单候选列表")
    @GetMapping("/preview")
    public Result<Map<String, Object>> preview(@NotNull(message = "订单ID不能为空") @RequestParam Long orderId) {
        Order order = orderService.getById(orderId);
        List<Map<String, Object>> candidates = dispatchService.getCandidates(orderId);
        if (candidates.isEmpty()) {
            return Result.error(400, "当前无可用配送员");
        }
        Map<String, Object> orderMap = new HashMap<>();
        orderMap.put("id", order.getId());
        orderMap.put("orderNo", order.getOrderNo());
        orderMap.put("senderAddress", order.getSenderAddress());
        orderMap.put("receiverAddress", order.getReceiverAddress());
        orderMap.put("senderLng", order.getSenderLng());
        orderMap.put("senderLat", order.getSenderLat());
        orderMap.put("receiverLng", order.getReceiverLng());
        orderMap.put("receiverLat", order.getReceiverLat());
        orderMap.put("pickupLng", order.getPickupLng());
        orderMap.put("pickupLat", order.getPickupLat());
        orderMap.put("pickupAddress", order.getPickupAddress());
        Map<String, Object> data = new HashMap<>();
        data.put("order", orderMap);
        data.put("candidates", candidates);
        return Result.success(data);
    }

    @Operation(summary = "手动派单")
    @PostMapping("/assign")
    public Result<Void> assign(
            @RequestBody Map<String, Long> params,
            @RequestHeader(value = "Idempotent-Token", required = false) String idempotentToken) {
        if (!idempotentUtil.checkAndSet(idempotentToken)) {
            log.warn("重复派单请求，幂等键: {}", idempotentToken);
            return Result.error(429, "请勿重复提交");
        }
        Long orderId = params.get("orderId");
        Long courierId = params.get("courierId");
        try {
            dispatchService.dispatchOrder(orderId, courierId);
            return Result.success();
        } catch (Exception e) {
            idempotentUtil.release(idempotentToken);
            throw e;
        }
    }

    @Operation(summary = "自动派单")
    @PostMapping("/auto")
    public Result<Map<String, Object>> autoDispatch(
            @RequestHeader(value = "Idempotent-Token", required = false) String idempotentToken) {
        if (!idempotentUtil.checkAndSet(idempotentToken)) {
            log.warn("重复自动派单请求，幂等键: {}", idempotentToken);
            return Result.error(429, "请勿重复提交");
        }
        try {
            return dispatchService.autoDispatch();
        } catch (Exception e) {
            idempotentUtil.release(idempotentToken);
            throw e;
        }
    }

    @Operation(summary = "批量派单")
    @PostMapping("/batch")
    public Result<Map<String, Object>> batchDispatch(
            @RequestBody List<Long> orderIds,
            @RequestHeader(value = "Idempotent-Token", required = false) String idempotentToken) {
        if (!idempotentUtil.checkAndSet(idempotentToken)) {
            log.warn("重复批量派单请求，幂等键: {}", idempotentToken);
            return Result.error(429, "请勿重复提交");
        }
        try {
            return dispatchService.batchDispatch(orderIds);
        } catch (Exception e) {
            idempotentUtil.release(idempotentToken);
            throw e;
        }
    }
}
