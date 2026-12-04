package com.studenthelp.backend.student;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface StudentProfileRepository extends JpaRepository<StudentProfile, String> {
    List<StudentProfile> findByInstitutionIdOrderByFullNameAsc(String institutionId);

    Optional<StudentProfile> findByInstitutionIdAndId(String institutionId, String id);

    Optional<StudentProfile> findByInstitutionIdAndUserId(String institutionId, String userId);

    Optional<StudentProfile> findByInstitutionIdAndRollNoIgnoreCase(String institutionId, String rollNo);

    boolean existsByInstitutionIdAndRollNoIgnoreCase(String institutionId, String rollNo);
}
