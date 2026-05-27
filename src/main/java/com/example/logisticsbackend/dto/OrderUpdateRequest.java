package com.example.logisticsbackend.dto;

import lombok.Data;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 订单更新请求 DTO
 * 
 * 面试知识点：
 * - 支持部分更新：所有字段都是 Optional
 * - @Valid 触发校验，配合 @Validated 在 Controller 层开启
 * - String 字段允许传空字符串表示"不变"（由 Service 层判断 null 来决定是否更新）
 */
@Data
public class OrderUpdateRequest {

    // ===== 物品 & 优先级 =====
    @Size(max = 100, message = "物品名称不超过100字")
    private String goodsName;

    /** 0=普通 1=加急 2=特急 */
    private Integer priority;

    /** 订单状态：0=待取件 1=待派单 2=配送中 3=已签收 4=异常 */
    private Integer status;

    // ===== 发货人 =====
    @Size(max = 50, message = "发货人姓名不超过50字")
    private String senderName;

    @Size(max = 20, message = "发货人电话不超过20位")
    private String senderPhone;

    @Size(max = 200, message = "发货地址不超过200字")
    private String senderAddress;

    // ===== 收货人 =====
    @Size(max = 50, message = "收货人姓名不超过50字")
    private String receiverName;

    @Size(max = 20, message = "收货人电话不超过20位")
    private String receiverPhone;

    @Size(max = 200, message = "收货地址不超过200字")
    private String receiverAddress;

    // ===== 派单 =====
    /** 分配的配送员ID（派单时填） */
    private Long courierId;

    /** 分配的配送员姓名（派单时填） */
    private String courierName;

    // ===== 坐标（地理编码回填） =====
    private Double senderLng;
    private Double senderLat;
    private Double receiverLng;
    private Double receiverLat;
    private Double pickupLng;
    private Double pickupLat;
}
