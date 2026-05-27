package com.example.logisticsbackend.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.example.logisticsbackend.common.Result;
import com.example.logisticsbackend.entity.ExceptionOrder;
import com.example.logisticsbackend.entity.Order;
import com.example.logisticsbackend.mapper.ExceptionOrderMapper;
import com.example.logisticsbackend.mapper.OrderMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class ExceptionOrderService {

    @Autowired
    private ExceptionOrderMapper exceptionOrderMapper;

    @Autowired
    private OrderMapper orderMapper;

    public Result<ExceptionOrder> submit(ExceptionOrder exceptionOrder) {
        if (exceptionOrder.getOrderId() == null)
            return Result.error("订单ID不能为空");

        exceptionOrder.setCreateTime(LocalDateTime.now());
        exceptionOrder.setHandleStatus(0);
        exceptionOrderMapper.insert(exceptionOrder);

        // 更新订单状态为异常(4)
        Order order = orderMapper.selectById(exceptionOrder.getOrderId());
        if (order != null) {
            order.setStatus(4);
            order.setUpdateTime(LocalDateTime.now());
            orderMapper.updateById(order);
        }

        return Result.success(exceptionOrder);
    }

    public Result<List<ExceptionOrder>> list() {
        QueryWrapper<ExceptionOrder> qw = new QueryWrapper<>();
        qw.orderByDesc("create_time");
        List<ExceptionOrder> list = exceptionOrderMapper.selectList(qw);
        return Result.success(list);
    }

    public Result<ExceptionOrder> handle(Long id, String handleResult) {
        ExceptionOrder eo = exceptionOrderMapper.selectById(id);
        if (eo == null) {
            return Result.error("异常记录不存在");
        }

        eo.setHandleStatus(2);
        eo.setHandleResult(handleResult);
        eo.setUpdateTime(LocalDateTime.now());
        exceptionOrderMapper.updateById(eo);

        // 订单重新变为配送中(2)
        Order order = orderMapper.selectById(eo.getOrderId());
        if (order != null) {
            order.setStatus(2);
            order.setUpdateTime(LocalDateTime.now());
            orderMapper.updateById(order);
        }

        return Result.success(eo);
    }
}
