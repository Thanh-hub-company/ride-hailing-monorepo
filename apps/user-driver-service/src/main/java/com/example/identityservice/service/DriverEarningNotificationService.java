package com.example.identityservice.service;

import com.example.commoncontracts.event.DriverEarningPostedEvent;
import com.example.identityservice.domain.entity.DriverEarningNotification;
import com.example.identityservice.domain.repository.DriverEarningNotificationRepository;
import com.example.identityservice.dto.DriverEarningNotificationResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class DriverEarningNotificationService {

    private final DriverEarningNotificationRepository notificationRepository;

    public DriverEarningNotificationService(DriverEarningNotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    @Transactional
    public void recordEarning(DriverEarningPostedEvent event) {
        if (event == null || event.driverId() == null || event.tripId() == null
                || event.netAmount() == null || event.commissionAmount() == null
                || event.reference() == null || event.reference().isBlank()) {
            throw new IllegalArgumentException("Driver earning event is missing required notification data");
        }
        if (notificationRepository.findByReference(event.reference()).isPresent()) {
            return;
        }

        DriverEarningNotification notification = new DriverEarningNotification();
        notification.setDriverId(event.driverId());
        notification.setTripId(event.tripId());
        notification.setNetAmount(event.netAmount());
        notification.setCommissionAmount(event.commissionAmount());
        notification.setReference(event.reference());
        notification.setCreatedAt(event.createdAt());
        notificationRepository.save(notification);
    }

    @Transactional(readOnly = true)
    public List<DriverEarningNotificationResponse> getNotifications(UUID driverId) {
        return notificationRepository.findByDriverIdOrderByCreatedAtDesc(driverId).stream()
                .map(notification -> new DriverEarningNotificationResponse(
                        notification.getId(),
                        notification.getTripId(),
                        notification.getNetAmount(),
                        notification.getCommissionAmount(),
                        notification.getReference(),
                        notification.getCreatedAt()
                ))
                .toList();
    }
}
