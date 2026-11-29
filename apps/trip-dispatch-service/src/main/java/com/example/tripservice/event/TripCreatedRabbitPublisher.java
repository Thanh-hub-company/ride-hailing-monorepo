package com.example.tripservice.event;

import com.example.tripservice.config.RabbitMqConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@ConditionalOnProperty(prefix = "trip.messaging.rabbitmq", name = "enabled", havingValue = "true")
/**
 * Chuyển TripCreatedEvent nội bộ thành message RabbitMQ với routing key trip.created.
 */
public class TripCreatedRabbitPublisher {

    private static final Logger log = LoggerFactory.getLogger(TripCreatedRabbitPublisher.class);

    private final RabbitTemplate rabbitTemplate;

    public TripCreatedRabbitPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    // Đợi transaction tạo chuyến commit rồi mới gửi; việc gửi chạy bất đồng bộ để không chặn request.
    @Async("rabbitEventExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void publish(TripCreatedEvent event) {
        try {
            rabbitTemplate.convertAndSend(
                    RabbitMqConfig.EXCHANGE,
                    RabbitMqConfig.TRIP_CREATED_ROUTING_KEY,
                    event
            );
        } catch (AmqpException exception) {
            // Ghi log lỗi broker; không làm request tạo chuyến đã commit bị thất bại.
            log.error("Failed to publish trip.created event for trip {}", event.tripId(), exception);
        }
    }
}
