package com.studenthelp.backend.application;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ApplicationStatusHistoryRepository extends JpaRepository<ApplicationStatusHistory, String> {
    List<ApplicationStatusHistory> findByInstitutionIdAndApplicationIdOrderByChangedAtAsc(
            String institutionId,
            String applicationId
    );
}
