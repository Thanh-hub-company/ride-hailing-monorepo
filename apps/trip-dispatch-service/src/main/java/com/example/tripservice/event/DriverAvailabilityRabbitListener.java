package com.example.tripservice.event;

import com.example.commoncontracts.event.DriverAvailabilityChangedEvent;
import com.example.tripservice.config.RabbitMqConfig;
import com.example.tripservice.service.TripService;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(prefix = "trip.messaging.rabbitmq", name = "enabled", havingValue = "true")
/**
 * Nhận trạng thái tài xế từ queue và thu hồi các offer đang chờ khi tài xế không còn sẵn sàng.
 */
public class DriverAvailabilityRabbitListener {

    private final TripService tripService;

    public DriverAvailabilityRabbitListener(TripService tripService) {
        this.tripService = tripService;
    }

    // Mỗi message driver.status.changed được chuyển sang TripService để cập nhật offer liên quan.
    @RabbitListener(queues = RabbitMqConfig.TRIP_STATUS_QUEUE)
    public void onDriverAvailabilityChanged(DriverAvailabilityChangedEvent event) {
        tripService.handleDriverAvailabilityChanged(event);
    }
}
