package com.example.telemetryservice.controller;

import com.example.telemetryservice.dto.GpsUpdatePayload;
import com.example.telemetryservice.dto.LocationUpdateDto;
import com.example.telemetryservice.service.LocationTrackingService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.time.Instant;

/**
 * WEBSOCKET HANDLER: Tiếp nhận luồng dữ liệu GPS thời gian thực từ Mobile App của Tài xế
 * - Công nghệ: Spring WebSocket (STOMP/TextWebSocketHandler) kết hợp Redis GEO.
 * - Luồng dữ liệu: Mobile App -> WebSocket -> Ingest Payload -> Redis GEO (Cập nhật tức thời).
 */
@Component
public class TelemetryWebSocketHandler extends TextWebSocketHandler {

    private final LocationTrackingService locationTrackingService;
    private final ObjectMapper objectMapper;

    public TelemetryWebSocketHandler(LocationTrackingService locationTrackingService,
                                     ObjectMapper objectMapper) {
        this.locationTrackingService = locationTrackingService;
        this.objectMapper = objectMapper;
    }

    /**
     * Xử lý gói tin tọa độ GPS gửi qua kết nối WebSocket:
     * - Parse payload JSON thành đối tượng GpsUpdatePayload.
     * - Chuyển tiếp tới LocationTrackingService để ghi nhận vị trí vào Redis GEO.
     */
    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        GpsUpdatePayload payload = objectMapper.readValue(message.getPayload(), GpsUpdatePayload.class);

        LocationUpdateDto updateDto = new LocationUpdateDto(
                payload.driverId(),
                payload.latitude(),
                payload.longitude(),
                payload.heading(),
                payload.speed(),
                Instant.now()
        );

        locationTrackingService.updateDriverLocation(updateDto);
        session.sendMessage(new TextMessage("{\"status\":\"SUCCESS\"}"));
    }
}