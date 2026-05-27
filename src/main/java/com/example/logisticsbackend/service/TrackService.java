package com.example.logisticsbackend.service;

import com.example.logisticsbackend.common.Result;
import com.example.logisticsbackend.entity.DeliveryTrack;

import java.util.List;

public interface TrackService {
    Result<List<DeliveryTrack>> getTrackByOrderId(Long orderId);
    Result<List<DeliveryTrack>> getTrackByCourierId(Long courierId);
    Result<Void> uploadTrack(DeliveryTrack track);

    Result<DeliveryTrack> getLatestTrack(Long courierId);
}
