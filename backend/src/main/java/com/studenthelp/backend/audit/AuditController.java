package com.studenthelp.backend.audit;

import com.studenthelp.backend.common.ApiResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/audit-events")
public class AuditController {

    private final AuditService auditService;

    public AuditController(AuditService auditService) {
        this.auditService = auditService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'OFFICER')")
    public ApiResponse<List<AuditService.AuditEventDto>> listAuditEvents(
            @RequestParam(required = false) AuditAction action,
            @RequestParam(required = false) String search
    ) {
        return ApiResponse.ok(auditService.listForTenant(action, search));
    }
}
