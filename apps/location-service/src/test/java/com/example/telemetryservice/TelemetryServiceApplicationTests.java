package com.example.telemetryservice;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = "messaging.rabbitmq.enabled=false")
class TelemetryServiceApplicationTests {

    @Test
    void contextLoads() {
    }

}
