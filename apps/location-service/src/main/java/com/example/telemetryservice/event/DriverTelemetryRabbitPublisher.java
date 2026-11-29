package com.example.telemetryservice.event;

import com.example.commoncontracts.event.DriverTelemetryEvent;
import com.example.telemetryservice.config.RabbitMqConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(prefix = "messaging.rabbitmq", name = "enabled", havingValue = "true")
/**
 * Publish tọa độ GPS đã được location service ghi vào Redis để các consumer nhận realtime.
 */
public class DriverTelemetryRabbitPublisher {

    private static final Logger log = LoggerFactory.getLogger(DriverTelemetryRabbitPublisher.class);
    private final RabbitTemplate rabbitTemplate;

    public DriverTelemetryRabbitPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    // Nhận event nội bộ và gửi driver.telemetry.gps bất đồng bộ sau khi Redis đã được cập nhật.
    @Async("rabbitEventExecutor")
    @EventListener
    public void publish(DriverTelemetryEvent event) {
        try {
            rabbitTemplate.convertAndSend(
                    RabbitMqConfig.EXCHANGE,
                    RabbitMqConfig.DRIVER_TELEMETRY_ROUTING_KEY,
                    event
            );
        } catch (AmqpException exception) {
            // Nếu broker lỗi, ghi log; thao tác lưu GPS vào Redis đã hoàn thành độc lập.
            log.error("Failed to publish driver.telemetry.gps event for driver {}", event.driverId(), exception);
        }
    }
}
