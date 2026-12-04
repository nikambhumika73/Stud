package com.studenthelp.backend.job;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface JobPostingRepository extends JpaRepository<JobPosting, String> {
    List<JobPosting> findByInstitutionIdOrderByCreatedAtDesc(String institutionId);

    List<JobPosting> findByInstitutionIdAndCompanyIdOrderByCreatedAtDesc(String institutionId, String companyId);

    Optional<JobPosting> findByInstitutionIdAndId(String institutionId, String id);
}
