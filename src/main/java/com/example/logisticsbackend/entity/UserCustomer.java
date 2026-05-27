package com.example.logisticsbackend.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("t_user_customer")
public class UserCustomer {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String phone;
    private String password;
    private String nickname;
    private Integer status;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
