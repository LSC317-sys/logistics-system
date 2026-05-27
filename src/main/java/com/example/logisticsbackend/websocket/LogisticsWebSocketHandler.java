package com.example.logisticsbackend.websocket;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class LogisticsWebSocketHandler extends TextWebSocketHandler {
    private static final Logger log = LoggerFactory.getLogger(LogisticsWebSocketHandler.class);
    private static final int MAX_SESSIONS = 500;

    private final Map<String, WebSocketSession> sessions = new ConcurrentHashMap<>();
    private final Map<Long, Set<String>> courierSubscription = new ConcurrentHashMap<>();
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        if (sessions.size() >= MAX_SESSIONS) {
            session.close(CloseStatus.POLICY_VIOLATION);
            log.warn("连接数超过上限 {}，拒绝连接: {}", MAX_SESSIONS, session.getId());
            return;
        }
        sessions.put(session.getId(), session);
        log.info("WebSocket 连接建立: {}", session.getId());
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        String payload = message.getPayload();
        log.info("WebSocket 接收到消息: {}", payload);

        try {
            Map<String, Object> msg = objectMapper.readValue(payload, Map.class);
            String type = (String) msg.get("type");

            if ("subscribe".equals(type)) {
                Long courierId = ((Number) msg.get("courierId")).longValue();
                courierSubscription.computeIfAbsent(courierId, k -> ConcurrentHashMap.newKeySet())
                        .add(session.getId());
                log.info("session {} 订阅配送员: {}", session.getId(), courierId);

            } else if ("location".equals(type)) {
                // 配送员位置上报 → 广播给所有客户端
                String courierId = String.valueOf(msg.get("courierId"));
                Object lat = msg.get("latitude");
                Object lon = msg.get("longitude");

                Map<String, Object> pushMsg = Map.of(
                        "type", "location",
                        "courierId", courierId,
                        "latitude", lat,
                        "longitude", lon,
                        "time", LocalDateTime.now().toString()
                );

                broadcast(pushMsg);
                log.info("广播配送员位置: {} -> {},{}", courierId, lat, lon);

            } else if ("ping".equals(type)) {
                session.sendMessage(new TextMessage("{\"type\":\"pong\"}"));
                log.debug("WebSocket 心跳响应: {}", session.getId());
            }

        } catch (Exception e) {
            log.error("WebSocket 处理消息时出错: {}", e.getMessage());
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) throws Exception {
        sessions.remove(session.getId());
        courierSubscription.values().forEach(set -> set.remove(session.getId()));
        log.info("WebSocket 连接关闭: {}", session.getId());
    }

    // 推送新轨迹点给订阅者
    public void pushNewTrack(Long courierId, Object trackData) {
        Set<String> subscriberSessions = courierSubscription.get(courierId);
        if (subscriberSessions == null || subscriberSessions.isEmpty()) return;

        try {
            String json = objectMapper.writeValueAsString(trackData);
            TextMessage message = new TextMessage(json);
            for (String sessionId : subscriberSessions) {
                WebSocketSession s = sessions.get(sessionId);
                if (s != null && s.isOpen()) {
                    s.sendMessage(message);
                }
            }
        } catch (Exception e) {
            log.error("WebSocket 推送轨迹异常", e);
        }
    }

    // 广播消息给所有在线客户端
    public void broadcast(Object message) {
        try {
            String json = objectMapper.writeValueAsString(message);
            TextMessage msg = new TextMessage(json);
            for (WebSocketSession s : sessions.values()) {
                if (s.isOpen()) {
                    s.sendMessage(msg);
                }
            }
        } catch (Exception e) {
            log.error("WebSocket 推送轨迹异常", e);
        }
    }
}
