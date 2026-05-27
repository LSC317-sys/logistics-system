package com.example.logisticsbackend.service;

import com.example.logisticsbackend.common.Result;
import com.example.logisticsbackend.entity.SignRecord;
import com.example.logisticsbackend.entity.Order;
import com.example.logisticsbackend.mapper.SignRecordMapper;
import com.example.logisticsbackend.mapper.OrderMapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class SignRecordService {

    @Autowired
    private SignRecordMapper signRecordMapper;

    @Autowired
    private OrderMapper orderMapper;

    public Result<SignRecord> sign(SignRecord signRecord) {
        if (signRecord.getOrderId() == null) {
            return Result.error("订单ID不能为空");
        }
        if (signRecord.getCourierId() == null) {
            return Result.error("配送员ID不能为空");
        }

        signRecord.setSignTime(LocalDateTime.now());
        signRecord.setStatus(1);
        signRecordMapper.insert(signRecord);

        // 更新订单状态为已签收(3)
        Order order = orderMapper.selectById(signRecord.getOrderId());
        if (order != null) {
            order.setStatus(3);
            order.setUpdateTime(LocalDateTime.now());
            orderMapper.updateById(order);
        }

        return Result.success(signRecord);
    }

    public Result<SignRecord> getByOrderId(Long orderId) {
        QueryWrapper<SignRecord> qw = new QueryWrapper<>();
        qw.eq("order_id", orderId).orderByDesc("create_time").last("LIMIT 1");
        SignRecord record = signRecordMapper.selectOne(qw);
        return Result.success(record);
    }

    public Result<List<SignRecord>> list() {
        QueryWrapper<SignRecord> qw = new QueryWrapper<>();
        qw.orderByDesc("create_time");
        List<SignRecord> list = signRecordMapper.selectList(qw);
        return Result.success(list);
    }
}
