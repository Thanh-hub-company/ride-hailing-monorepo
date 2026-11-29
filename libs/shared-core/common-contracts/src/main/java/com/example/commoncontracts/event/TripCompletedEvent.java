package com.example.commoncontracts.event;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record TripCompletedEvent(
        UUID tripId,
        UUID customerId,
        UUID driverId,
        BigDecimal finalFare,
        String currency,
        String paymentMethod,
        Instant completedAt
) {
    public TripCompletedEvent(UUID tripId, UUID customerId, UUID driverId, BigDecimal finalFare, String currency) {
        this(tripId, customerId, driverId, finalFare, currency, null, Instant.now());
    }

    public TripCompletedEvent(UUID tripId, UUID customerId, UUID driverId, BigDecimal finalFare,
                              String currency, String paymentMethod) {
        this(tripId, customerId, driverId, finalFare, currency, paymentMethod, Instant.now());
    }

    public TripCompletedEvent(UUID tripId, UUID customerId, UUID driverId, BigDecimal finalFare,
                              String currency, Instant completedAt) {
        this(tripId, customerId, driverId, finalFare, currency, null, completedAt);
    }
}