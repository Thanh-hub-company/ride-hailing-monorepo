package com.example.telemetryservice.config;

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
@ConditionalOnProperty(prefix = "messaging.rabbitmq", name = "enabled", havingValue = "true")
/**
 * Khai báo topology RabbitMQ mà location service dùng cho trạng thái tài xế và dữ liệu GPS.
 */
public class RabbitMqConfig {

    // Topic exchange chung; routing key tách luồng trạng thái tài xế và GPS.
    public static final String EXCHANGE = "ride-hailing.events";
    public static final String DRIVER_STATUS_QUEUE = "location-driver-status-events";
    public static final String DRIVER_STATUS_ROUTING_KEY = "driver.status.changed";
    public static final String DRIVER_TELEMETRY_QUEUE = "driver-telemetry-events";
    public static final String DRIVER_TELEMETRY_ROUTING_KEY = "driver.telemetry.gps";

    @Bean
    public TopicExchange rideHailingEventsExchange() {
        // Durable để cấu hình exchange được giữ khi RabbitMQ restart.
        return new TopicExchange(EXCHANGE, true, false);
    }

    @Bean
    public Queue locationDriverStatusEventsQueue() {
        // Queue location service dùng để xóa vị trí tài xế đã offline/bận.
        return QueueBuilder.durable(DRIVER_STATUS_QUEUE).build();
    }

    @Bean
    public Queue driverTelemetryEventsQueue() {
        // Queue nhận tọa độ GPS để phát tiếp tới các client qua WebSocket.
        return QueueBuilder.durable(DRIVER_TELEMETRY_QUEUE).build();
    }

    @Bean
    public Binding locationDriverStatusEventsBinding(
                                                      @Qualifier("locationDriverStatusEventsQueue") Queue locationDriverStatusEventsQueue,
                                                      TopicExchange rideHailingEventsExchange) {
        // Nối sự kiện driver.status.changed vào queue trạng thái của location service.
        return BindingBuilder.bind(locationDriverStatusEventsQueue)
                .to(rideHailingEventsExchange)
                .with(DRIVER_STATUS_ROUTING_KEY);
    }

    @Bean
    public Binding driverTelemetryEventsBinding(
                                                 @Qualifier("driverTelemetryEventsQueue") Queue driverTelemetryEventsQueue,
                                                 TopicExchange rideHailingEventsExchange) {
        // Nối sự kiện driver.telemetry.gps vào queue GPS.
        return BindingBuilder.bind(driverTelemetryEventsQueue)
                .to(rideHailingEventsExchange)
                .with(DRIVER_TELEMETRY_ROUTING_KEY);
    }

    @Bean
    public Jackson2JsonMessageConverter rabbitJsonMessageConverter() {
        // Chuẩn hóa payload sự kiện liên service dưới dạng JSON.
        return new Jackson2JsonMessageConverter();
    }

    @Bean("rabbitEventExecutor")
    public Executor rabbitEventExecutor() {
        // Chạy publisher nền để gửi message không làm chậm luồng cập nhật vị trí.
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(1);
        executor.setMaxPoolSize(2);
        executor.setQueueCapacity(100);
        executor.setThreadNamePrefix("rabbit-event-");
        executor.initialize();
        return executor;
    }
}
