package com.studenthelp.backend.tenant;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface InstitutionSettingsRepository extends JpaRepository<InstitutionSettings, String> {
    Optional<InstitutionSettings> findByInstitutionId(String institutionId);
}
