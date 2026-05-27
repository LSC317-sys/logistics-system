package com.example.logisticsbackend.controller;

import com.example.logisticsbackend.common.Result;
import com.example.logisticsbackend.entity.DeliveryTrack;
import com.example.logisticsbackend.service.TrackService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;

import java.util.List;

@Tag(name = "轨迹追踪")
@RestController
@RequestMapping("/track")

public class TrackController {
    @Autowired
    private TrackService trackService;
    @Operation(summary = "按订单查轨迹")
    @GetMapping("/order/{orderId}")
    public Result<List<DeliveryTrack>> getTrackByOrderId(@PathVariable Long orderId) {
        return trackService.getTrackByOrderId(orderId);
    }
    @Operation(summary = "按配送员查轨迹")
   @GetMapping("/courier/{courierId}")
    public Result<List<DeliveryTrack>> getTrackByCourierId(@PathVariable Long courierId) {
        return trackService.getTrackByCourierId(courierId);
    }
    @Operation(summary = "上传轨迹点")
    @PostMapping("/upload")
    public Result<Void> uploadTrack(@RequestBody DeliveryTrack track) {
        return trackService.uploadTrack(track);
    }
}
