package com.example.logisticsbackend.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.logisticsbackend.common.Result;
import com.example.logisticsbackend.entity.Courier;
import com.example.logisticsbackend.service.CourierService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;

import java.util.List;
import java.util.Map;

/**
 * 配送员管理 Controller
 *
 * 面试知识点：
 * - Controller 只做参数接收 + 响应封装，业务逻辑全在 Service 层
 * - 不直接注入 Mapper，保持三层架构（Controller → Service → Mapper）
 * - Service 层统一处理：业务校验、WebSocket 广播、异常抛出
 */
@Tag(name = "配送员管理")
@RestController
@RequestMapping("/couriers")
public class CourierController {

    @Autowired
    private CourierService courierService;

    @Operation(summary = "配送员列表（分页+搜索）")
    @GetMapping
    public Result<?> list(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status) {
        if (pageNum <= 0 || pageSize <= 0 || pageSize > 100) {
            return Result.success(courierService.listAll());
        }
        return Result.success(courierService.list(pageNum, pageSize, keyword, status));
    }

    @Operation(summary = "配送员详情")
    @GetMapping("/{id}")
    public Result<Courier> get(@PathVariable Long id) {
        return Result.success(courierService.getById(id));
    }

    @Operation(summary = "空闲配送员列表")
    @GetMapping("/free")
    public Result<List<Courier>> getFreeCouriers() {
        return Result.success(courierService.getFreeCouriers());
    }

    @Operation(summary = "新增配送员")
    @PostMapping
    public Result<Courier> create(@RequestBody Courier courier) {
        courier.setStatus(1); // 默认空闲
        return Result.success(courierService.create(courier));
    }

    @Operation(summary = "更新配送员")
    @PutMapping("/{id}")
    public Result<Courier> update(@PathVariable Long id, @RequestBody Courier courier) {
        courierService.update(id, courier);
        return Result.success(courierService.getById(id));
    }

    @Operation(summary = "删除配送员")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        courierService.delete(id);
        return Result.success(null);
    }

    /**
     * 手动切换配送员状态（管理员操作）
     * 状态码：1=空闲  2=配送中  3=离线
     */
    @Operation(summary = "更新配送员状态")
    @PutMapping("/{id}/status")
    public Result<Void> updateStatus(@PathVariable Long id, @RequestBody Map<String, Integer> body) {
        Integer status = body.get("status");
        if (status == null || status < 1 || status > 3) {
            return Result.error(400, "状态码无效，有效值：1=空闲 2=配送中 3=离线");
        }
        courierService.updateStatus(id, status);
        return Result.success();
    }

    // ========== GPS 位置上报 ==========
    @Operation(summary = "上报GPS位置")
    @PostMapping("/{id}/location")
    public Result<Void> updateLocation(@PathVariable Long id, @RequestBody Map<String, Double> location) {
        Double lat = location.get("latitude");
        Double lon = location.get("longitude");
        return courierService.updateLocation(id, lat, lon);
    }
}
