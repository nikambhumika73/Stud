package com.studenthelp.backend.iam;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AppUserRepository extends JpaRepository<AppUser, String> {
    List<AppUser> findByInstitutionIdOrderByCreatedAtDesc(String institutionId);

    Optional<AppUser> findByInstitutionIdAndId(String institutionId, String id);

    Optional<AppUser> findByInstitutionIdAndEmailIgnoreCase(String institutionId, String email);

    boolean existsByInstitutionIdAndEmailIgnoreCase(String institutionId, String email);

    boolean existsByInstitutionIdAndRollNoIgnoreCase(String institutionId, String rollNo);
}
