package com.studenthelp.backend.application;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ApplicationRepository extends JpaRepository<Application, String> {
    Optional<Application> findByInstitutionIdAndId(String institutionId, String id);

    Optional<Application> findByInstitutionIdAndStudentIdAndJobId(String institutionId, String studentId, String jobId);

    List<Application> findByInstitutionIdAndStudentIdOrderByAppliedAtDesc(String institutionId, String studentId);

    List<Application> findByInstitutionIdAndCompanyIdOrderByAppliedAtDesc(String institutionId, String companyId);

    List<Application> findByInstitutionIdOrderByAppliedAtDesc(String institutionId);

    boolean existsByInstitutionIdAndCompanyIdAndStudentId(String institutionId, String companyId, String studentId);
}
