package com.example.logisticsbackend.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.example.logisticsbackend.common.Result;
import com.example.logisticsbackend.entity.DeliveryTrack;
import com.example.logisticsbackend.mapper.DeliveryTrackMapper;
import com.example.logisticsbackend.service.TrackService;
import com.example.logisticsbackend.websocket.LogisticsWebSocketHandler;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;

@Service
public class TrackServiceImpl implements TrackService {
    @Autowired
    private DeliveryTrackMapper trackMapper;
    @Autowired
    private LogisticsWebSocketHandler webSocketHandler;
    @Autowired
    private TrackBuffer trackBuffer;
    @Override
    public Result<List<DeliveryTrack>> getTrackByOrderId(Long orderId) {
        List<DeliveryTrack> tracks = trackMapper.selectByOrderId(orderId);
        return Result.success(tracks);
    }

    @Override
    public Result<List<DeliveryTrack>> getTrackByCourierId(Long courierId) {
        List<DeliveryTrack> tracks = trackMapper.selectByCourierId(courierId);
        return Result.success(tracks);
    }

    @Override
    public Result<Void> uploadTrack(DeliveryTrack track) {
        if (track.getLatitude()==null||track.getLongitude()==null) return Result.error("经纬度不能为空");
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        track.setLocationTime(sdf.format(new Date()));
        trackBuffer.submit(track);
        webSocketHandler.pushNewTrack(track.getCourierId(), track);
        return Result.success();
    }

    @Override
    public Result<DeliveryTrack> getLatestTrack(Long courierId) {
        QueryWrapper<DeliveryTrack> qw = new QueryWrapper<>();
        qw.eq("courier_id", courierId).orderByDesc("location_time").last("limit 1");
        DeliveryTrack track = trackMapper.selectOne(qw);
        return Result.success(track);
    }
}
