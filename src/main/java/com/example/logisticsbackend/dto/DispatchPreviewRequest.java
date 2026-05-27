package com.example.logisticsbackend.dto;

import jakarta.validation.constraints.NotNull;

/**
 * 派单预览请求（仅预览配送员候选，不实际派单）
 */
public class DispatchPreviewRequest {

    @NotNull(message = "订单ID不能为空")
    private Long orderId;

    public Long getOrderId() { return orderId; }
    public void setOrderId(Long orderId) { this.orderId = orderId; }
}
