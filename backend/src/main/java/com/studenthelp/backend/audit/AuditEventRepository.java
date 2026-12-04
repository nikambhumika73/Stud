package com.studenthelp.backend.audit;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AuditEventRepository extends JpaRepository<AuditEvent, String> {
    List<AuditEvent> findByInstitutionIdOrderByCreatedAtDesc(String institutionId);
    List<AuditEvent> findByInstitutionIdAndActionOrderByCreatedAtDesc(String institutionId, AuditAction action);
}
