package com.example.logisticsbackend.controller;

import com.example.logisticsbackend.common.Result;
import com.example.logisticsbackend.service.StatsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;

import java.util.Map;

@Tag(name = "数据统计")
@RestController
@RequestMapping("/stats")
public class StatsController {

    @Autowired
    private StatsService statsService;

    @Operation(summary = "数据概览")
    @GetMapping("/overview")
    public Result<Map<String, Object>> overview() {
        return Result.success(statsService.getOverview());
    }

    @Operation(summary = "24小时趋势")
    @GetMapping("/trend")
    public Result<Map<String, Object>> trend() {
        return Result.success(statsService.getTrend());
    }
}
