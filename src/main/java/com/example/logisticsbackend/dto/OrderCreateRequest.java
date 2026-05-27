package com.example.logisticsbackend.dto;

import lombok.Data;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * 创建订单请求 DTO
 *
 * 面试知识点：
 * - DTO（Data Transfer Object）专门用于接收请求参数
 * - @NotBlank 不能为 null、空字符串、纯空格
 * - @Size 限制字符串长度
 * - 与 Entity 分离，避免暴露数据库字段
 */
@Data
public class OrderCreateRequest {

    @NotBlank(message = "发货人姓名不能为空")
    private String senderName;

    @NotBlank(message = "发货人电话不能为空")
    @Pattern(regexp = "^1[3-9]\\d{9}$", message = "请输入正确的手机号（11位以1开头的数字）")
    private String senderPhone;

    @NotBlank(message = "发货人地址不能为空")
    private String senderAddress;

    @NotBlank(message = "收货人姓名不能为空")
    private String receiverName;

    @NotBlank(message = "收货人电话不能为空")
    @Pattern(regexp = "^1[3-9]\\d{9}$", message = "请输入正确的手机号（11位以1开头的数字）")
    private String receiverPhone;

    @NotBlank(message = "收货人地址不能为空")
    private String receiverAddress;

    private String goodsName;
    private Integer priority; // 0-普通 1-加急 2-特急
}
