package com.example.telemetryservice.event;

import com.example.commoncontracts.enums.DriverStatus;
import com.example.commoncontracts.event.DriverAvailabilityChangedEvent;
import com.example.commoncontracts.event.DriverTelemetryEvent;
import com.example.telemetryservice.config.RabbitMqConfig;
import com.example.telemetryservice.service.LocationTrackingService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(prefix = "messaging.rabbitmq", name = "enabled", havingValue = "true")
/**
 * Xử lý các event tài xế: dọn vị trí GEO khi không khả dụng và broadcast GPS qua WebSocket.
 */
public class LocationRabbitListener {

    private final LocationTrackingService locationTrackingService;
    private final SimpMessagingTemplate messagingTemplate;

    public LocationRabbitListener(LocationTrackingService locationTrackingService,
                                  SimpMessagingTemplate messagingTemplate) {
        this.locationTrackingService = locationTrackingService;
        this.messagingTemplate = messagingTemplate;
    }

    // OFFLINE/OFFERED/BUSY không được xem là tài xế sẵn sàng tìm chuyến trong Redis GEO.
    @RabbitListener(queues = RabbitMqConfig.DRIVER_STATUS_QUEUE)
    public void onDriverAvailabilityChanged(DriverAvailabilityChangedEvent event) {
        if (event.newStatus() != DriverStatus.AVAILABLE) {
            locationTrackingService.removeDriverLocation(event.driverId());
        }
    }

    // Broadcast tới client subscribe /topic/driver-locations sau khi nhận message GPS từ RabbitMQ.
    @RabbitListener(queues = RabbitMqConfig.DRIVER_TELEMETRY_QUEUE)
    public void onDriverTelemetry(DriverTelemetryEvent event) {
        messagingTemplate.convertAndSend("/topic/driver-locations", event);
    }
}
