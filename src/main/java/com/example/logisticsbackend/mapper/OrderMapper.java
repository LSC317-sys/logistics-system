package com.example.logisticsbackend.mapper;

import com.example.logisticsbackend.entity.Order;
import org.apache.ibatis.annotations.Mapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface OrderMapper extends BaseMapper<Order> {

    @Select("SELECT * FROM t_order WHERE status = 1 ORDER BY create_time DESC")
    List<Order> selectUnassignedOrders();

    @Select("SELECT * FROM t_order WHERE order_no=#{orderNo}")
    Order selectByOrderNo(@Param("orderNo") String orderNo);

    /**
     * 按小时统计今日订单数（SQL 级聚合，避免全量查询到内存）
     */
    @Select("SELECT HOUR(create_time) AS hourKey, COUNT(*) AS cnt " +
            "FROM t_order " +
            "WHERE create_time >= CURDATE() AND create_time < CURDATE() + INTERVAL 1 DAY " +
            "GROUP BY HOUR(create_time) " +
            "ORDER BY hourKey")
    List<Map<String, Object>> countTodayByHour();
}
