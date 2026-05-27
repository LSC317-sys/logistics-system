package com.example.logisticsbackend.controller;

import com.example.logisticsbackend.common.Result;
import com.example.logisticsbackend.entity.ExceptionOrder;
import com.example.logisticsbackend.service.ExceptionOrderService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;

import java.util.Map;

@Tag(name = "异常订单")
@RestController
@RequestMapping("/exception")
public class ExceptionOrderController {
    @Autowired
    private ExceptionOrderService exceptionOrderService;
    @Operation(summary = "提交异常")
    @PostMapping
    public Result<ExceptionOrder> submit(@RequestBody ExceptionOrder exceptionOrder) {
        return exceptionOrderService.submit(exceptionOrder);
    }
    @Operation(summary = "异常列表")
    @GetMapping
    public Result<?> list() {
        return exceptionOrderService.list();
    }
    @Operation(summary = "处理异常")
    @PutMapping("/{id}/handle")
    public Result<ExceptionOrder> handle(@PathVariable Long id, @RequestBody Map<String, String> body) {
        return exceptionOrderService.handle(id, body.get("handleResult"));
    }
}
