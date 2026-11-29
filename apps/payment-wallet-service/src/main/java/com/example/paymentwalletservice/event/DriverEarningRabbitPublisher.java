package com.example.paymentwalletservice.event;

import com.example.commoncontracts.event.DriverEarningPostedEvent;
import com.example.paymentwalletservice.config.RabbitMqConfig;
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
 * Publish driver.earning.posted sau khi bút toán ví đã được commit.
 */
public class DriverEarningRabbitPublisher {

    private static final Logger log = LoggerFactory.getLogger(DriverEarningRabbitPublisher.class);
    private final RabbitTemplate rabbitTemplate;

    public DriverEarningRabbitPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    // Chỉ gửi sau commit; identity service dùng event này để tạo thông báo thu nhập cho tài xế.
    @Async("rabbitEventExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void publish(DriverEarningPostedEvent event) {
        try {
            rabbitTemplate.convertAndSend(
                    RabbitMqConfig.EXCHANGE,
                    RabbitMqConfig.DRIVER_EARNING_ROUTING_KEY,
                    event
            );
        } catch (AmqpException exception) {
            // Ghi lại lỗi gửi message; không làm đảo ngược ledger đã commit.
            log.error("Failed to publish driver.earning.posted event for trip {}", event.tripId(), exception);
        }
    }
}
