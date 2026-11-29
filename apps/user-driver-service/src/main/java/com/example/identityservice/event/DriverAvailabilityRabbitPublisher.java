package com.example.identityservice.event;

import com.example.commoncontracts.event.DriverAvailabilityChangedEvent;
import com.example.identityservice.config.RabbitMqConfig;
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
@ConditionalOnProperty(prefix = "messaging.rabbitmq", name = "enabled", havingValue = "true")
/**
 * Phát driver.status.changed để location và trip service đồng bộ trạng thái tài xế.
 */
public class DriverAvailabilityRabbitPublisher {

    private static final Logger log = LoggerFactory.getLogger(DriverAvailabilityRabbitPublisher.class);
    private final RabbitTemplate rabbitTemplate;

    public DriverAvailabilityRabbitPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    // Chỉ gửi sau khi DB commit; sự kiện chứa trạng thái cũ/mới để consumer quyết định hành động.
    @Async("rabbitEventExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void publish(DriverAvailabilityChangedEvent event) {
        try {
            rabbitTemplate.convertAndSend(
                    RabbitMqConfig.EXCHANGE,
                    RabbitMqConfig.DRIVER_STATUS_ROUTING_KEY,
                    event
            );
        } catch (AmqpException exception) {
            // Lỗi broker được ghi log để tra cứu, không rollback cập nhật trạng thái đã commit.
            log.error("Failed to publish driver.status.changed event for driver {}", event.driverId(), exception);
        }
    }
}
