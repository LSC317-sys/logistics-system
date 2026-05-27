package com.example.logisticsbackend.controller;

import com.example.logisticsbackend.common.Result;
import com.example.logisticsbackend.entity.SignRecord;
import com.example.logisticsbackend.service.SignRecordService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;

import java.util.List;

@Tag(name = "签收记录")
@RestController
@RequestMapping("/sign")

public class SignRecordController {

    @Autowired
    private SignRecordService signRecordService;

    @Operation(summary = "创建签收记录")
    @PostMapping
    public Result<SignRecord> sign(@RequestBody SignRecord signRecord) {
        return signRecordService.sign(signRecord);
    }

    @Operation(summary = "按订单查询签收")
    @GetMapping("/order/{orderId}")
    public Result<SignRecord> getByOrderId(@PathVariable Long orderId) {
        return signRecordService.getByOrderId(orderId);
    }

    @Operation(summary = "签收记录列表")
    @GetMapping("/list")
    public Result<List<SignRecord>> list() {
        return signRecordService.list();
    }
}
