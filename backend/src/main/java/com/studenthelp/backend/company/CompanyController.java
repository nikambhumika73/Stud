package com.studenthelp.backend.company;

import com.studenthelp.backend.common.ApiResponse;
import com.studenthelp.backend.security.UserPrincipal;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/companies")
public class CompanyController {

    private final CompanyService companyService;

    public CompanyController(CompanyService companyService) {
        this.companyService = companyService;
    }

    @PostMapping("/register")
    public ResponseEntity<ApiResponse<CompanyService.CompanyDto>> register(
            @Valid @RequestBody CompanyService.RegisterCompanyRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(companyService.registerCompany(request), "Company registration submitted for approval"));
    }

    @GetMapping
    public ApiResponse<List<CompanyService.CompanyDto>> listCompanies(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.ok(companyService.listCompanies(principal));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('RECRUITER', 'OFFICER', 'ADMIN')")
    public ApiResponse<CompanyService.CompanyDto> updateCompany(
            @PathVariable String id,
            @Valid @RequestBody CompanyService.UpdateCompanyRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ApiResponse.ok(companyService.updateCompany(id, request, principal), "Company profile saved");
    }

    @PatchMapping("/{id}/approval")
    @PreAuthorize("hasAnyRole('ADMIN', 'OFFICER')")
    public ApiResponse<CompanyService.CompanyDto> decideApproval(
            @PathVariable String id,
            @Valid @RequestBody CompanyService.DecideApprovalRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        CompanyService.CompanyDto updated = companyService.decideApproval(id, request, principal);
        return ApiResponse.ok(updated, "Company " + updated.approvalStatus().getWireValue().toLowerCase());
    }
}
