package com.example.tripservice.dto;

import com.example.commoncontracts.enums.OfferStatus;
import com.example.commoncontracts.enums.ServiceType;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record PendingOfferResponse(
        UUID offerId,
        UUID tripId,
        String tripCode,
        OfferStatus offerStatus,
        ServiceType serviceType,
        double pickupLatitude,
        double pickupLongitude,
        double dropoffLatitude,
        double dropoffLongitude,
        BigDecimal fareAmount,
        Instant expiresAt
) {}
