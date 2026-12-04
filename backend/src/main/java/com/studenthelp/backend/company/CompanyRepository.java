package com.studenthelp.backend.company;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CompanyRepository extends JpaRepository<Company, String> {
    List<Company> findByInstitutionIdOrderBySubmittedAtDesc(String institutionId);

    Optional<Company> findByInstitutionIdAndId(String institutionId, String id);

    boolean existsByInstitutionIdAndRecruiterEmailIgnoreCase(String institutionId, String recruiterEmail);
}
