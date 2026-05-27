package com.example.logisticsbackend.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.logisticsbackend.entity.Courier;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface CourierMapper extends BaseMapper<Courier> {

    @Select("SELECT * FROM t_courier WHERE status = 1")
    List<Courier> selectFreeCouriers();

    @Select("SELECT * FROM t_courier WHERE status = 1 AND current_load < max_load")
    List<Courier> selectAvailableCouriers();

    @Select("SELECT c.*, COUNT(o.id) AS delivery_count " +
            "FROM t_courier c " +
            "LEFT JOIN t_order o ON o.courier_id = c.id AND o.status IN (2,3) " +
            "WHERE c.status != 3 " +
            "GROUP BY c.id")
    List<Courier> selectCourierWithLoad();
}