package com.example.logisticsbackend.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.logisticsbackend.entity.DeliveryTrack;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper

public interface DeliveryTrackMapper extends BaseMapper<DeliveryTrack> {
    @Select("SELECT * FROM t_delivery_track WHERE courier_id = #{courierId}")
    List<DeliveryTrack> selectByCourierId(Long courierId);
    @Select("SELECT * FROM t_delivery_track WHERE order_id = #{orderId}")
    List<DeliveryTrack> selectByOrderId(Long orderId);
    @Select("SELECT * FROM t_delivery_track WHERE courier_id = #{courierId} ORDER BY location_time DESC LIMIT 1")
    DeliveryTrack selectLatestByCourierId(Long courierId);

    @Insert("<script>" +
        "INSERT INTO t_delivery_track (courier_id, order_id, longitude, latitude, location_time, create_time) VALUES " +
        "<foreach collection='list' item='item' separator=','>" +
        "(#{item.courierId}, #{item.orderId}, #{item.longitude}, #{item.latitude}, #{item.locationTime}, #{item.createTime})" +
        "</foreach>" +
        "</script>")
    int batchInsert(List<DeliveryTrack> list);

}
