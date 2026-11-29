package com.example.identityservice.config;

import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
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
 * Khai báo exchange dùng chung và topology nhận thông báo thu nhập cho identity service.
 */
public class RabbitMqConfig {

    // Exchange dùng chung giữa các service; mỗi loại sự kiện có routing key riêng.
    public static final String EXCHANGE = "ride-hailing.events";
    public static final String DRIVER_STATUS_ROUTING_KEY = "driver.status.changed";
    public static final String DRIVER_EARNING_QUEUE = "driver-earning-events";
    public static final String DRIVER_EARNING_ROUTING_KEY = "driver.earning.posted";

    @Bean
    public TopicExchange rideHailingEventsExchange() {
        // Durable để exchange không mất khi broker khởi động lại.
        return new TopicExchange(EXCHANGE, true, false);
    }

    @Bean
    public Queue driverEarningEventsQueue() {
        // Queue nhận thông báo thu nhập do payment-wallet-service phát.
        return QueueBuilder.durable(DRIVER_EARNING_QUEUE).build();
    }

    @Bean
    public Binding driverEarningEventsBinding(Queue driverEarningEventsQueue,
                                              TopicExchange rideHailingEventsExchange) {
        // Định tuyến driver.earning.posted tới queue của identity service.
        return BindingBuilder.bind(driverEarningEventsQueue)
                .to(rideHailingEventsExchange)
                .with(DRIVER_EARNING_ROUTING_KEY);
    }

    @Bean
    public Jackson2JsonMessageConverter rabbitJsonMessageConverter() {
        // Dùng JSON làm định dạng message trao đổi giữa các microservice.
        return new Jackson2JsonMessageConverter();
    }

    @Bean("rabbitEventExecutor")
    public Executor rabbitEventExecutor() {
        // Publisher dùng executor riêng để không gửi message ngay trên request thread.
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(1);
        executor.setMaxPoolSize(2);
        executor.setQueueCapacity(100);
        executor.setThreadNamePrefix("rabbit-event-");
        executor.initialize();
        return executor;
    }
}
