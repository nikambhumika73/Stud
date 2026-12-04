package com.studenthelp.backend.notification;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface NotificationRepository extends JpaRepository<PlacementNotification, String> {
    List<PlacementNotification> findByInstitutionIdAndUserIdOrderByCreatedAtDesc(String institutionId, String userId);

    Optional<PlacementNotification> findByInstitutionIdAndUserIdAndId(String institutionId, String userId, String id);
}
