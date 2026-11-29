package com.example.paymentwalletservice.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;

@Configuration
@EnableAsync
@ConditionalOnProperty(prefix = "messaging.rabbitmq", name = "enabled", havingValue = "true")
/**
 * Khai báo queue thanh toán nhận chuyến hoàn tất và exchange dùng để phát thu nhập tài xế.
 */
public class RabbitMqConfig {

    // Exchange chung nhận event từ trip service và định tuyến theo routing key.
    public static final String EXCHANGE = "ride-hailing.events";
    public static final String TRIP_COMPLETED_QUEUE = "trip-completed-events";
    public static final String TRIP_COMPLETED_ROUTING_KEY = "trip.completed";
    public static final String DRIVER_EARNING_ROUTING_KEY = "driver.earning.posted";

    @Bean
    public TopicExchange rideHailingEventsExchange() {
        // Durable để giữ exchange qua các lần restart broker.
        return new TopicExchange(EXCHANGE, true, false);
    }

    @Bean
    public Queue tripCompletedEventsQueue() {
        // Queue để payment service nhận sự kiện chuyến đã hoàn thành.
        return QueueBuilder.durable(TRIP_COMPLETED_QUEUE).build();
    }

    @Bean
    public Binding tripCompletedEventsBinding(Queue tripCompletedEventsQueue,
                                              TopicExchange rideHailingEventsExchange) {
        // Chỉ định tuyến trip.completed đến queue xử lý thanh toán.
        return BindingBuilder.bind(tripCompletedEventsQueue)
                .to(rideHailingEventsExchange)
                .with(TRIP_COMPLETED_ROUTING_KEY);
    }

    @Bean
    public Jackson2JsonMessageConverter rabbitJsonMessageConverter() {
        // Dùng JSON để các service trao đổi event theo contract chung.
        return new Jackson2JsonMessageConverter();
    }

    @Bean("rabbitEventExecutor")
    public Executor rabbitEventExecutor() {
        // Gửi event nền, giới hạn tài nguyên riêng cho luồng message.
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(1);
        executor.setMaxPoolSize(2);
        executor.setQueueCapacity(100);
        executor.setThreadNamePrefix("rabbit-event-");
        executor.initialize();
        return executor;
    }
}
