package com.example.identityservice.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record DriverEarningNotificationResponse(
        UUID notificationId,
        UUID tripId,
        BigDecimal netAmount,
        BigDecimal commissionAmount,
        String reference,
        Instant createdAt
) {
}
