package com.studenthelp.backend.student;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ResumeRepository extends JpaRepository<Resume, String> {
    Optional<Resume> findFirstByInstitutionIdAndStudentIdAndActiveTrueOrderByUploadedAtDesc(
            String institutionId,
            String studentId
    );

    List<Resume> findByInstitutionIdAndStudentIdAndActiveTrue(String institutionId, String studentId);
}
