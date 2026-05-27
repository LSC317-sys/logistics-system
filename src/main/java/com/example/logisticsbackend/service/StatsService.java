package com.example.logisticsbackend.service;

import java.util.Map;

public interface StatsService {
    Map<String, Object> getOverview();
    Map<String, Object> getTrend();
}
