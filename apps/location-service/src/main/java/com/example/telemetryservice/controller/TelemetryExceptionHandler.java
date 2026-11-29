package com.example.telemetryservice.controller;

import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;
import java.util.Map;

/**
 * XỬ LÝ LỖI TẬP TRUNG (Global Exception Handler) cho Telemetry Service
 * - Bắt các ngoại lệ phát sinh khi giao tiếp với hạ tầng lưu trữ phân tán (Redis).
 */
@RestControllerAdvice
public class TelemetryExceptionHandler {

    /**
     * Bắt các lỗi DataAccessException (bao gồm RedisConnectionFailureException, QueryTimeoutException, ...)
     * khi Redis Server gặp sự cố hoặc mất kết nối.
     * Trả về HTTP 503 SERVICE_UNAVAILABLE với thông báo rõ ràng cho client.
     */
    @ExceptionHandler(DataAccessException.class)
    public ResponseEntity<Map<String, Object>> handleDataAccessException(DataAccessException exception) {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of(
                "timestamp", Instant.now().toString(),
                "status", HttpStatus.SERVICE_UNAVAILABLE.value(),
                "error", "Location storage unavailable",
                "message", "Không thể kết nối Redis để lưu vị trí tài xế"
        ));
    }
}
