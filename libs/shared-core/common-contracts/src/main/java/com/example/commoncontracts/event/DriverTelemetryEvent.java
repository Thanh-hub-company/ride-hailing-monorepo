package com.example.commoncontracts.event;

import java.time.Instant;
import java.util.UUID;

public record DriverTelemetryEvent(
        UUID driverId,
        double latitude,
        double longitude,
        Double headingDegrees,
        Double speedMetersPerSecond,
        Instant timestamp
) {
}
