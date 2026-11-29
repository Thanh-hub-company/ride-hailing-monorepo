package com.example.tripservice.event;

import com.example.commoncontracts.enums.ServiceType;
import com.example.commoncontracts.enums.TripStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record TripCreatedEvent(
        UUID tripId,
        String tripCode,
        UUID customerId,
        ServiceType serviceType,
        TripStatus status,
        double pickupLatitude,
        double pickupLongitude,
        double dropoffLatitude,
        double dropoffLongitude,
        BigDecimal fareAmount,
        Instant occurredAt
) {
}
