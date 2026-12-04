package com.studenthelp.backend.notification;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AnnouncementRepository extends JpaRepository<Announcement, String> {
    List<Announcement> findByInstitutionIdAndActiveTrueOrderByPostedAtDesc(String institutionId);
}
