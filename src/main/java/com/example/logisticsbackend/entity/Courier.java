package com.example.logisticsbackend.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("t_courier")
public class Courier {
    @TableId(type = IdType.AUTO)
    private Long id;

    private String name;
    private String phone;
    private Integer status;       // 1-空闲 2-配送中 3-离线
    private Double latitude;
    private Double longitude;

    @TableField("create_time")
    private LocalDateTime createTime;

    @TableField("update_time")
    private LocalDateTime updateTime;

    private Integer currentLoad;
    private Integer maxLoad;
    private Double rating;
    private Double onTimeRate;
    private Integer totalOrders;
    private Double currentLat;

    @TableField("current_lng")
    private Double currentLng;

    @TableField("location_time")
    private LocalDateTime locationTime;

    // 关联 t_user 表，COURIER 角色登录后通过此字段查询自己的配送员记录
    private Long userId;

    // ========== 非数据库字段，由 Service 层填充（供前端使用） ==========
    @TableField(exist = false)
    private String username;

    @TableField(exist = false)
    private String realName;

    @TableField(exist = false)
    private Integer todayDeliveryCount;

    @TableField(exist = false)
    private Integer totalDeliveryCount;

    @TableField(exist = false)
    private LocalDateTime lastActiveTime;
}
