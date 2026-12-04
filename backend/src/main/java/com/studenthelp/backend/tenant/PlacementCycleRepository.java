package com.studenthelp.backend.tenant;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PlacementCycleRepository extends JpaRepository<PlacementCycle, String> {
    List<PlacementCycle> findByInstitutionIdOrderByCycleNameDesc(String institutionId);
    Optional<PlacementCycle> findByInstitutionIdAndCycleName(String institutionId, String cycleName);
}
