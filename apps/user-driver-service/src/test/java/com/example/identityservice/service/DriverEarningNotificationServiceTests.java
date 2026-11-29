package com.example.identityservice.service;

import com.example.commoncontracts.event.DriverEarningPostedEvent;
import com.example.identityservice.domain.entity.DriverEarningNotification;
import com.example.identityservice.domain.repository.DriverEarningNotificationRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DriverEarningNotificationServiceTests {

    @Mock
    private DriverEarningNotificationRepository notificationRepository;

    @Test
    void recordsEachEarningReferenceOnlyOnce() {
        DriverEarningNotificationService service =
                new DriverEarningNotificationService(notificationRepository);
        UUID driverId = UUID.randomUUID();
        UUID tripId = UUID.randomUUID();
        DriverEarningPostedEvent event = new DriverEarningPostedEvent(
                driverId,
                tripId,
                new BigDecimal("24000.00"),
                new BigDecimal("6000.00"),
                "EARN-TEST-001"
        );
        DriverEarningNotification existing = new DriverEarningNotification();
        when(notificationRepository.findByReference(event.reference()))
                .thenReturn(Optional.empty(), Optional.of(existing));

        service.recordEarning(event);
        service.recordEarning(event);

        verify(notificationRepository, times(1)).save(org.mockito.ArgumentMatchers.any(DriverEarningNotification.class));
    }
}
