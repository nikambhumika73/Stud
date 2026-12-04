package com.studenthelp.backend.placement;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PlacementRecordRepository extends JpaRepository<PlacementRecord, String> {
    List<PlacementRecord> findByInstitutionIdAndCycleNameOrderByVerifiedAtDesc(String institutionId, String cycleName);

    List<PlacementRecord> findByInstitutionIdOrderByVerifiedAtDesc(String institutionId);

    List<PlacementRecord> findByInstitutionIdAndCompanyIdOrderByVerifiedAtDesc(String institutionId, String companyId);

    Optional<PlacementRecord> findByInstitutionIdAndStudentIdAndJobId(
            String institutionId,
            String studentId,
            String jobId
    );
}
