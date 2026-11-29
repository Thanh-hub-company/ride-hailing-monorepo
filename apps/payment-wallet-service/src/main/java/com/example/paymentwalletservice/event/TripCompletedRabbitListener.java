package com.example.paymentwalletservice.event;

import com.example.commoncontracts.event.TripCompletedEvent;
import com.example.paymentwalletservice.config.RabbitMqConfig;
import com.example.paymentwalletservice.service.PaymentService;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(prefix = "messaging.rabbitmq", name = "enabled", havingValue = "true")
/**
 * Nhận trip.completed từ trip service và chuyển sang quy trình thanh toán/ghi nhận thu nhập.
 */
public class TripCompletedRabbitListener {

    private final PaymentService paymentService;

    public TripCompletedRabbitListener(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    // Rabbit listener gọi service giao dịch; kiểm tra dữ liệu, tạo payment nếu chưa có rồi ghi earning.
    @RabbitListener(queues = RabbitMqConfig.TRIP_COMPLETED_QUEUE)
    public void onTripCompleted(TripCompletedEvent event) {
        paymentService.processCompletedTrip(event);
    }
}
