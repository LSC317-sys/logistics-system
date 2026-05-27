package com.example.logisticsbackend.controller;

import com.example.logisticsbackend.common.IdempotentUtil;
import com.example.logisticsbackend.common.Result;
import com.example.logisticsbackend.dto.OrderCreateRequest;
import com.example.logisticsbackend.dto.OrderUpdateRequest;
import com.example.logisticsbackend.entity.Order;
import com.example.logisticsbackend.service.OrderService;
import org.springframework.beans.factory.annotation.Autowired;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.apache.poi.xssf.streaming.SXSSFWorkbook;
import org.apache.poi.xssf.streaming.SXSSFSheet;
import org.apache.poi.xssf.streaming.SXSSFRow;
import jakarta.validation.Valid;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;

import java.util.List;
import java.util.Map;

/**
 * 订单管理 Controller
 */
@Tag(name = "订单管理")
@RestController
@RequestMapping("/orders")
@Validated
public class OrderController {

    private static final Logger log = LoggerFactory.getLogger(OrderController.class);

    @Autowired
    private OrderService orderService;

    @Autowired
    private IdempotentUtil idempotentUtil;

    @Operation(summary = "订单列表分页")
    @GetMapping
    public Result<?> list(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String orderNo,
            @RequestParam(required = false) String receiverName,
            @RequestParam(required = false) String receiverPhone,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String priority,
            @RequestParam(required = false) String region) {
        if (pageNum <= 0 || pageSize <= 0 || pageSize > 100) {
            return Result.success(orderService.listAll());
        }
        return Result.success(orderService.list(pageNum, pageSize, orderNo, receiverName, receiverPhone, status, priority, region));
    }

    @Operation(summary = "订单详情")
    @GetMapping("/{id}")
    public Result<Order> getById(@PathVariable Long id) {
        return Result.success(orderService.getById(id));
    }

    @Operation(summary = "创建订单")
    @PostMapping
    public Result<Order> create(
            @Valid @RequestBody OrderCreateRequest request,
            @RequestHeader(value = "Idempotent-Token", required = false) String idempotentToken) {
        if (!idempotentUtil.checkAndSet(idempotentToken)) {
            log.warn("重复创建订单请求，幂等键: {}", idempotentToken);
            return Result.error(429, "请勿重复提交");
        }
        try {
            return Result.success(orderService.create(request));
        } catch (Exception e) {
            idempotentUtil.release(idempotentToken);
            throw e;
        }
    }

    @Operation(summary = "更新订单")
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id,
                               @Valid @RequestBody OrderUpdateRequest request) {
        orderService.updateFromDto(id, request);
        return Result.success();
    }

    @Operation(summary = "删除订单")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id,
                               HttpServletRequest request) {
        String role = (String) request.getAttribute("role");
        if (!("ADMIN".equals(role) || "MANAGER".equals(role))) {
            return Result.error(403, "仅管理员可删除订单");
        }
        orderService.delete(id);
        return Result.success();
    }

    @Operation(summary = "回填坐标")
    @PutMapping("/{id}/geocode")
    public Result<Void> geocode(
            @PathVariable Long id,
            @RequestBody Map<String, Double> coords) {
        Order order = new Order();
        order.setId(id);
        if (coords.containsKey("senderLng")) order.setSenderLng(coords.get("senderLng"));
        if (coords.containsKey("senderLat")) order.setSenderLat(coords.get("senderLat"));
        if (coords.containsKey("receiverLng")) order.setReceiverLng(coords.get("receiverLng"));
        if (coords.containsKey("receiverLat")) order.setReceiverLat(coords.get("receiverLat"));
        if (coords.containsKey("pickupLng")) order.setPickupLng(coords.get("pickupLng"));
        if (coords.containsKey("pickupLat")) order.setPickupLat(coords.get("pickupLat"));
        orderService.update(id, order);
        return Result.success();
    }

    @Operation(summary = "待派单列表")
    @GetMapping("/pending")
    public Result<List<Order>> getPendingOrders() {
        return Result.success(orderService.getPendingOrders());
    }

    @Operation(summary = "已派单列表")
    @GetMapping("/dispatched")
    public Result<List<Order>> getDispatchedOrders() {
        return Result.success(orderService.getDispatchedOrders());
    }

    @Operation(summary = "批量地理编码")
    @PostMapping("/geocode-batch")
    public Result<Map<String, Object>> batchGeocode() {
        log.info("[批量地理编码] 开始扫描坐标为空的订单...");
        List<Order> orders = orderService.listAll();
        int total = 0, success = 0, failed = 0, skipped = 0;
        for (Order order : orders) {
            if (order.getSenderLng() != null && order.getSenderLat() != null
                    && order.getReceiverLng() != null && order.getReceiverLat() != null) {
                skipped++;
                continue;
            }
            total++;
            try {
                boolean ok = orderService.geocodeOrder(order);
                if (ok) success++;
                else failed++;
            } catch (Exception e) {
                log.error("[批量地理编码] 订单 {} 异常: {}", order.getId(), e.getMessage());
                failed++;
            }
        }
        log.info("[批量地理编码] 完成！共处理 {} 个空坐标订单，成功{}，失败{}，跳过已有坐标{}",
                total, success, failed, skipped);
        return Result.success(Map.of(
                "total", total, "success", success,
                "failed", failed, "skipped", skipped
        ));
    }

    @Operation(summary = "最近订单")
    @GetMapping("/latest")
    public Result<List<Order>> getLatest() {
        return Result.success(orderService.getLatestOrders());
    }

    @Operation(summary = "搜索订单")
    @GetMapping("/search")
    public Result<List<Order>> search(@RequestParam String keyword) {
        return Result.success(orderService.search(keyword));
    }

    /**
     * 流式分页导出订单 Excel
     *
     * 每次加载 500 条记录，循环写入 Sheet，避免全量加载到内存导致 OOM
     */
    @Operation(summary = "导出订单Excel")
    @GetMapping("/export")
    public void exportExcel(HttpServletRequest request,
                            HttpServletResponse response) throws Exception {
        String role = (String) request.getAttribute("role");
        if (!("ADMIN".equals(role) || "MANAGER".equals(role))) {
            response.setStatus(403);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"code\":403,\"msg\":\"仅管理员可导出\"}");
            return;
        }
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setHeader("Content-Disposition", "attachment;filename=orders.xlsx");

        String[] headers = {"订单号", "发货人", "发货地址", "收货人", "收货地址", "状态", "优先级", "创建时间"};
        String[] statusLabels = {"待取件", "待派单", "配送中", "已签收", "异常"};

        // 使用 SXSSFWorkbook 流式导出，内存中只保留 100 行
        try (SXSSFWorkbook wb = new SXSSFWorkbook(100)) {
            SXSSFSheet sheet = wb.createSheet("订单列表");

            // 写表头
            SXSSFRow headerRow = sheet.createRow(0);
            for (int i = 0; i < headers.length; i++) {
                headerRow.createCell(i).setCellValue(headers[i]);
            }

            // 分页查询，每次 500 条，流式写入
            int pageSize = 500;
            int pageNum = 1;
            int rowIndex = 1;
            long totalFetched = 0;

            while (true) {
                com.baomidou.mybatisplus.extension.plugins.pagination.Page<Order> page =
                        orderService.list(pageNum, pageSize, null, null, null, null, null, null);
                List<Order> batch = page.getRecords();
                if (batch == null || batch.isEmpty()) {
                    break;
                }

                for (Order o : batch) {
                    SXSSFRow row = sheet.createRow(rowIndex++);
                    row.createCell(0).setCellValue(o.getOrderNo() != null ? o.getOrderNo() : "");
                    row.createCell(1).setCellValue(o.getSenderName() != null ? o.getSenderName() : "");
                    row.createCell(2).setCellValue(o.getSenderAddress() != null ? o.getSenderAddress() : "");
                    row.createCell(3).setCellValue(o.getReceiverName() != null ? o.getReceiverName() : "");
                    row.createCell(4).setCellValue(o.getReceiverAddress() != null ? o.getReceiverAddress() : "");
                    row.createCell(5).setCellValue(
                        o.getStatus() != null && o.getStatus() >= 0 && o.getStatus() < statusLabels.length
                            ? statusLabels[o.getStatus()] : "未知");
                    row.createCell(6).setCellValue(o.getPriority() != null ? o.getPriority().toString() : "");
                    row.createCell(7).setCellValue(
                        o.getCreateTime() != null ? o.getCreateTime().toString() : "");
                }

                totalFetched += batch.size();
                pageNum++;

                // 如果当前页已没有更多数据，结束循环
                if (page.getCurrent() >= page.getPages()) {
                    break;
                }
            }

            log.info("[订单导出] 流式分页导出完成, 共 {} 条", totalFetched);
            wb.write(response.getOutputStream());
            wb.dispose();
        }
    }
}
