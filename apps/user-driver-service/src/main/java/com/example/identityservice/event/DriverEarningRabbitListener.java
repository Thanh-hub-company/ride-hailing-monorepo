package com.example.identityservice.event;

import com.example.commoncontracts.event.DriverEarningPostedEvent;
import com.example.identityservice.config.RabbitMqConfig;
import com.example.identityservice.service.DriverEarningNotificationService;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(prefix = "messaging.rabbitmq", name = "enabled", havingValue = "true")
/**
 * Nhận driver.earning.posted và lưu thông báo thu nhập vào identity database.
 */
public class DriverEarningRabbitListener {

    private final DriverEarningNotificationService notificationService;

    public DriverEarningRabbitListener(DriverEarningNotificationService notificationService) {
        this.notificationService = notificationService;
    }

    // Chuyển event cho service lưu thông báo; service xử lý idempotent để tránh thông báo trùng.
    @RabbitListener(queues = RabbitMqConfig.DRIVER_EARNING_QUEUE)
    public void onDriverEarningPosted(DriverEarningPostedEvent event) {
        notificationService.recordEarning(event);
    }
}
