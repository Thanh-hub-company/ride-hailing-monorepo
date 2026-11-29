package com.example.telemetryservice.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;

/**
 * CẤU HÌNH CÔNG NGHỆ: Spring Data Redis
 * - Chức năng: Khởi tạo kết nối và cung cấp StringRedisTemplate để tương tác với Redis Server.
 * - Mục đích sử dụng: Phục vụ các thao tác xử lý tọa độ không gian địa lý (Redis GEO) với độ trễ thấp
 *   cho việc theo dõi và tìm kiếm tài xế thời gian thực.
 */
@Configuration
public class RedisConfig {

    /**
     * Khởi tạo bean StringRedisTemplate:
     * - Key serializer & Value serializer đều ở dạng String, tối ưu cho việc lưu trữ Driver ID (UUID)
     *   và các lệnh không gian địa lý GEOADD, GEORADIUS.
     */
    @Bean
    public StringRedisTemplate stringRedisTemplate(RedisConnectionFactory connectionFactory) {
        return new StringRedisTemplate(connectionFactory);
    }
}
