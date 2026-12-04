package com.studenthelp.backend.tenant;

import com.studenthelp.backend.common.ApiResponse;
import com.studenthelp.backend.security.UserPrincipal;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/institution/settings")
public class InstitutionController {

    private final TenantService tenantService;

    public InstitutionController(TenantService tenantService) {
        this.tenantService = tenantService;
    }

    @GetMapping
    public ApiResponse<TenantService.InstitutionSettingsDto> getSettings() {
        return ApiResponse.ok(tenantService.getSettings());
    }

    @PutMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'OFFICER')")
    public ApiResponse<TenantService.InstitutionSettingsDto> updateSettings(
            @Valid @RequestBody TenantService.UpdateInstitutionSettingsRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ApiResponse.ok(tenantService.updateSettings(request, principal), "Institution governance policy saved");
    }
}
