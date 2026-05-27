package com.example.logisticsbackend.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableField;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("t_exception_order")
public class ExceptionOrder {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long orderId;
    private Long courierId;
    private Integer exceptionType;
    private String description;
    private Integer handleStatus;
    private String handleResult;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
