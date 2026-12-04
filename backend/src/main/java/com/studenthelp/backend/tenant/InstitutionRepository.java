package com.studenthelp.backend.tenant;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface InstitutionRepository extends JpaRepository<Institution, String> {
    Optional<Institution> findBySlugIgnoreCase(String slug);
}
