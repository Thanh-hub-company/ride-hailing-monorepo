package com.example.telemetryservice.service;

import com.example.telemetryservice.dto.LocationUpdateDto;
import com.example.commoncontracts.event.DriverTelemetryEvent;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.geo.Circle;
import org.springframework.data.geo.Distance;
import org.springframework.data.geo.GeoResults;
import org.springframework.data.geo.Metrics;
import org.springframework.data.geo.Point;
import org.springframework.data.redis.connection.RedisGeoCommands;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * SERVICE NGHIỆP VỤ: Quản lý định vị và tìm kiếm tài xế lân cận
 * - Công nghệ sử dụng: Redis Geospatial (Redis GEO) thông qua Spring Data Redis.
 * - Ưu điểm: Lưu trữ dữ liệu trong RAM (In-Memory), hỗ trợ tính toán khoảng cách cầu học (Haversine formula)
 *   với độ trễ cực thấp (< 5ms) phù hợp hệ thống gọi xe thời gian thực.
 */
@Service
public class LocationTrackingService {

    /**
     * Key Redis Sorted Set lưu trữ tọa độ của các tài xế đang trực tuyến (Online/Available)
     * Format trong Redis: GEOADD driver:locations <longitude> <latitude> <driverId>
     */
    private static final String GEO_KEY = "driver:locations";
    private final StringRedisTemplate redisTemplate;
    private final ApplicationEventPublisher eventPublisher;

    public LocationTrackingService(StringRedisTemplate redisTemplate, ApplicationEventPublisher eventPublisher) {
        this.redisTemplate = redisTemplate;
        this.eventPublisher = eventPublisher;
    }

    /**
     * CHỨC NĂNG: Cập nhật tọa độ thời gian thực của tài xế vào Redis GEO
     * - Công nghệ / Lệnh Redis: GEOADD driver:locations <longitude> <latitude> <driverId>
     * - Ý nghĩa: Nếu tài xế đã tồn tại trong key, tọa độ sẽ được ghi đè/cập nhật vị trí mới nhất.
     */
    public void updateDriverLocation(LocationUpdateDto location) {
        storeDriverLocation(location);
        // Redis vẫn được cập nhật đồng bộ để matching không đổi; event nội bộ sẽ được publisher gửi
        // qua RabbitMQ để broadcast vị trí tới các client WebSocket.
        eventPublisher.publishEvent(new DriverTelemetryEvent(
                location.driverId(),
                location.latitude(),
                location.longitude(),
                location.headingDegrees(),
                location.speedMetersPerSecond(),
                location.timestamp()
        ));
    }

    public void storeDriverLocation(LocationUpdateDto location) {
        redisTemplate.opsForGeo().add(
                GEO_KEY,
                new Point(location.longitude(), location.latitude()),
                location.driverId().toString()
        );
    }

    /**
     * CHỨC NĂNG: Tìm kiếm các tài xế lân cận điểm đón của khách hàng
     * - Công nghệ / Lệnh Redis: GEORADIUS driver:locations <lon> <lat> <radius> km WITHCOORD ASC
     * - Cơ chế:
     *   + Xác định hình tròn tìm kiếm (Circle) tâm (longitude, latitude) với bán kính radiusKm.
     *   + .includeCoordinates(): Đính kèm tọa độ (kinh độ, vĩ độ) của từng tài xế trả về.
     *   + .sortAscending(): Sắp xếp tài xế từ gần nhất đến xa nhất so với vị trí khách hàng.
     */
    public List<LocationUpdateDto> findNearbyDrivers(double latitude, double longitude, double radiusKm) {
        Point center = new Point(longitude, latitude);
        Distance radius = new Distance(radiusKm, Metrics.KILOMETERS);
        Circle area = new Circle(center, radius);

        RedisGeoCommands.GeoRadiusCommandArgs args = RedisGeoCommands.GeoRadiusCommandArgs.newGeoRadiusArgs()
                .includeCoordinates()
                .sortAscending();

        GeoResults<RedisGeoCommands.GeoLocation<String>> results = redisTemplate.opsForGeo().radius(GEO_KEY, area, args);

        if (results == null) {
            return Collections.emptyList();
        }

        return results.getContent().stream().map(result -> {
            String driverIdStr = result.getContent().getName();
            Point point = result.getContent().getPoint();
            return new LocationUpdateDto(
                    UUID.fromString(driverIdStr),
                    point != null ? point.getY() : 0.0,
                    point != null ? point.getX() : 0.0,
                    null,
                    null,
                    null
            );
        }).toList();
    }

    /**
     * CHỨC NĂNG: Xóa vị trí tài xế khỏi danh sách khả dụng
     * - Công nghệ / Lệnh Redis: ZREM driver:locations <driverId>
     * - Sử dụng khi: Tài xế chuyển sang trạng thái Offline hoặc đã nhận chuyến (In-trip/Busy).
     */
    public void removeDriverLocation(UUID driverId) {
        redisTemplate.opsForGeo().remove(GEO_KEY, driverId.toString());
    }
}