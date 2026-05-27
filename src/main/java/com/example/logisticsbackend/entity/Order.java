package com.example.logisticsbackend.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 订单实体
 *
 * 面试知识点：
 * - @TableName 映射数据库表名
 * - MyBatis Plus 的驼峰自动映射：create_time → createTime
 * - 时间字段用 LocalDateTime，可做范围查询、时区处理
 */
@Data
@TableName("t_order")
public class Order {
    // =====发货人信息===== //
    @TableId(type = IdType.AUTO)
    private Long id;
    private String senderName;
    private String senderPhone;
    private String senderAddress;
    private Double senderLng;
    private Double senderLat;
    // =====收货人信息===== //
    private String receiverName;
    private String receiverPhone;
    private String receiverAddress;
    private Double receiverLng;
    private Double receiverLat;
    private String orderNo;
    private String goodsName;
    private Integer status;
    private Long courierId;
    private String courierName;

    /** 创建时间，数据库已是 datetime 类型 */
    private LocalDateTime createTime;

    /** 更新时间，数据库已是 datetime 类型 */
    private LocalDateTime updateTime;

    private Integer priority;
    private String  expectedTime;
    private Double  pickupLat;
    private Double  pickupLng;
    private String  pickupAddress;
    private Integer estimatedDistance;

    /**
     * 逻辑删除标志：0=未删除  1=已删除
     * MyBatis Plus @TableLogic 自动：
     * - SELECT 追加 WHERE deleted=0
     * - DELETE 转为 UPDATE SET deleted=1
     */
    @TableLogic
    private Integer deleted;
}
