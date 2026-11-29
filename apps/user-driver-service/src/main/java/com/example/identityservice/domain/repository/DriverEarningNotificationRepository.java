package com.example.identityservice.domain.repository;

import com.example.identityservice.domain.entity.DriverEarningNotification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DriverEarningNotificationRepository extends JpaRepository<DriverEarningNotification, UUID> {
    Optional<DriverEarningNotification> findByReference(String reference);
    List<DriverEarningNotification> findByDriverIdOrderByCreatedAtDesc(UUID driverId);
}
