package com.example.apigateway.config;

import org.springframework.cloud.gateway.filter.ratelimit.KeyResolver;
import org.springframework.cloud.gateway.filter.ratelimit.RedisRateLimiter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import reactor.core.publisher.Mono;

import java.util.Objects;

/**
 * CẤU HÌNH CÔNG NGHỆ: Rate Limiting phân tán với Redis (Spring Cloud Gateway & Reactive Redis)
 * - Mục đích: Bảo vệ toàn bộ hệ thống Microservices khỏi quá tải, spam request và tấn công từ chối dịch vụ (DDoS).
 * - Chuẩn phi chức năng: NFR-SEC-007 (Rate Limiting).
 * - Cơ chế: Lưu trữ trạng thái Token Bucket tập trung trên Redis để kiểm soát lưu lượng đồng nhất trên mọi Gateway instance.
 */
@Configuration
public class RateLimiterConfig {

    /**
     * Cấu hình Thuật toán Token Bucket với RedisRateLimiter:
     * - replenishRate = 10: Tốc độ nạp 10 token/giây (bình quân 10 requests/s cho mỗi user/IP).
     * - burstCapacity = 20: Sức chứa tối đa của bucket là 20 tokens (cho phép bùng nổ tức thời tối đa 20 request).
     */
    @Bean
    public RedisRateLimiter redisRateLimiter() {
        return new RedisRateLimiter(10, 20);
    }

    /**
     * Trích xuất Định danh (KeyResolver) để tính hạn mức Rate Limit:
     * 1. Ưu tiên theo Header "X-User-Id" nếu request đã xác thực JWT.
     * 2. Nếu chưa đăng nhập / chưa có User ID, sử dụng địa chỉ Client IP Address.
     */
    @Bean
    @Primary
    public KeyResolver userKeyResolver() {
        return exchange -> {
            String userId = exchange.getRequest().getHeaders().getFirst("X-User-Id");
            if (userId != null && !userId.isBlank()) {
                return Mono.just(userId);
            }
            return Mono.just(
                    Objects.requireNonNull(exchange.getRequest().getRemoteAddress())
                            .getAddress()
                            .getHostAddress()
            );
        };
    }
}