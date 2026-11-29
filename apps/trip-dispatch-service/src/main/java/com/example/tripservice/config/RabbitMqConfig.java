package com.example.tripservice.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;

@Configuration
@EnableAsync
@ConditionalOnProperty(prefix = "trip.messaging.rabbitmq", name = "enabled", havingValue = "true")
/**
 * Khai báo topology RabbitMQ của trip service: exchange, queue và binding.
 * Các bean chỉ được tạo khi trip.messaging.rabbitmq.enabled=true.
 */
public class RabbitMqConfig {

    // Các service dùng chung topic exchange; routing key xác định loại sự kiện được định tuyến.
    public static final String EXCHANGE = "ride-hailing.events";
    public static final String TRIP_CREATED_QUEUE = "trip-created-events";
    public static final String TRIP_CREATED_ROUTING_KEY = "trip.created";
    public static final String TRIP_STATUS_QUEUE = "trip-dispatch-driver-status-events";
    public static final String DRIVER_STATUS_ROUTING_KEY = "driver.status.changed";

    @Bean
    public TopicExchange rideHailingEventsExchange() {
        // Exchange bền vững, không tự xóa; nhiều service có thể cùng khai báo exchange này.
        return new TopicExchange(EXCHANGE, true, false);
    }

    @Bean
    public Queue tripCreatedEventsQueue() {
        // Queue bền vững cho sự kiện chuyến mới; hiện chưa có consumer nghiệp vụ đăng ký queue này.
        return QueueBuilder.durable(TRIP_CREATED_QUEUE).build();
    }

    @Bean
    public Queue tripDispatchDriverStatusEventsQueue() {
        // Queue riêng để trip service nhận thay đổi trạng thái của tài xế.
        return QueueBuilder.durable(TRIP_STATUS_QUEUE).build();
    }

    @Bean
    public Binding tripCreatedEventsBinding(Queue tripCreatedEventsQueue,
                                            TopicExchange rideHailingEventsExchange) {
        // Chỉ chuyển trip.created vào queue này.
        return BindingBuilder.bind(tripCreatedEventsQueue)
                .to(rideHailingEventsExchange)
                .with(TRIP_CREATED_ROUTING_KEY);
    }

    @Bean
    public Binding tripDispatchDriverStatusEventsBinding(
                                                          @Qualifier("tripDispatchDriverStatusEventsQueue") Queue tripDispatchDriverStatusEventsQueue,
                                                          TopicExchange rideHailingEventsExchange) {
        // Trip service nghe trạng thái tài xế để thu hồi các offer còn chờ.
        return BindingBuilder.bind(tripDispatchDriverStatusEventsQueue)
                .to(rideHailingEventsExchange)
                .with(DRIVER_STATUS_ROUTING_KEY);
    }

    @Bean
    public Jackson2JsonMessageConverter rabbitJsonMessageConverter() {
        // Chuyển event Java thành JSON khi gửi và JSON thành object khi nhận.
        return new Jackson2JsonMessageConverter();
    }

    @Bean("rabbitEventExecutor")
    public Executor rabbitEventExecutor() {
        // Tách việc gửi event khỏi request thread; giới hạn số luồng và hàng đợi xử lý.
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(1);
        executor.setMaxPoolSize(2);
        executor.setQueueCapacity(100);
        executor.setThreadNamePrefix("rabbit-event-");
        executor.initialize();
        return executor;
    }
}
