package com.studenthelp.backend.common;

import com.studenthelp.backend.tenant.InstitutionRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/health")
public class HealthController {

    private final InstitutionRepository institutionRepository;

    public HealthController(InstitutionRepository institutionRepository) {
        this.institutionRepository = institutionRepository;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<Map<String, Object>>> health() {
        try {
            long tenants = institutionRepository.count();
            return ResponseEntity.ok(ApiResponse.ok(Map.of(
                    "status", "UP",
                    "service", "studenthelp-backend",
                    "database", "UP",
                    "tenants", tenants,
                    "timestamp", Instant.now().toString()
            )));
        } catch (Exception ex) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(new ApiResponse<>(false, Map.of(
                            "status", "DOWN",
                            "service", "studenthelp-backend",
                            "database", "DOWN",
                            "timestamp", Instant.now().toString()
                    ), "Database connectivity check failed"));
        }
    }
}
