package com.example.logisticsbackend.service.impl;

import com.example.logisticsbackend.entity.DeliveryTrack;
import com.example.logisticsbackend.mapper.DeliveryTrackMapper;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;

@Component
public class TrackBuffer {
    @Autowired
    private DeliveryTrackMapper trackMapper;
    
    private final BlockingQueue<DeliveryTrack> buffer = new LinkedBlockingQueue<>(5000);
    
    @PostConstruct
    public void startFlush() {
        Thread.ofVirtual().start(() -> {
            List<DeliveryTrack> batch = new ArrayList<>(100);
            while (true) {
                buffer.drainTo(batch, 100);
                if (!batch.isEmpty()) {
                    trackMapper.batchInsert(batch);  // 需要实现批量插入
                    batch.clear();
                }
                try {
                    Thread.sleep(200);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        });
    }
    
    public void submit(DeliveryTrack track) {
        buffer.offer(track);
    }
}