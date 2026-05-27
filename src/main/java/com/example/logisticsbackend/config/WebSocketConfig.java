package com.example.logisticsbackend.config;

import com.example.logisticsbackend.websocket.LogisticsWebSocketHandler;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

@Configuration
@EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer {

    @Autowired
    private LogisticsWebSocketHandler logisticsWebSocketHandler;  // ← 注入 Bean，不要 new

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(logisticsWebSocketHandler, "/ws/logistics")
                .setAllowedOrigins("*");
    }
}
