package com.studenthelp.backend.application;

import java.math.BigDecimal;

public interface PlacementRecorder {
    void recordVerifiedPlacement(
            String institutionId,
            String cycleName,
            String studentId,
            String studentName,
            String branch,
            String companyId,
            String companyName,
            String jobId,
            String jobTitle,
            BigDecimal packageLpa,
            String verifiedBy
    );
}
