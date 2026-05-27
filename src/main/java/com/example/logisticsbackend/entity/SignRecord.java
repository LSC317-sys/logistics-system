package com.example.logisticsbackend.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("t_sign_record")
public class SignRecord {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long orderId;
    private Long courierId;
    private LocalDateTime signTime;
    private Integer signType;
    private String signPerson;
    private String signPhoto;
    private String remark;
    private Integer status;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
