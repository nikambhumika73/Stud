package com.studenthelp.backend.application;

import com.studenthelp.backend.common.ApiResponse;
import com.studenthelp.backend.security.UserPrincipal;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/applications")
public class ApplicationController {

    private final ApplicationService applicationService;

    public ApplicationController(ApplicationService applicationService) {
        this.applicationService = applicationService;
    }

    @PostMapping
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<ApiResponse<ApplicationService.ApplicationDto>> submit(
            @Valid @RequestBody ApplicationService.SubmitApplicationRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        ApplicationService.ApplicationDto created = applicationService.submitApplication(request, principal);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(created, "Application submitted for " + created.jobTitle()));
    }

    @GetMapping("/me")
    @PreAuthorize("hasRole('STUDENT')")
    public ApiResponse<List<ApplicationService.ApplicationDto>> myApplications(
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ApiResponse.ok(applicationService.listMyApplications(principal));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('STUDENT')")
    public ApiResponse<Void> withdraw(
            @PathVariable String id,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        applicationService.withdrawApplication(id, principal);
        return ApiResponse.ok(null, "Application withdrawn");
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('RECRUITER', 'OFFICER', 'ADMIN')")
    public ApiResponse<List<ApplicationService.ApplicationDto>> listApplicants(
            @RequestParam(required = false) String jobId,
            @RequestParam(required = false) ApplicationStage stage,
            @RequestParam(required = false) String branch,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ApiResponse.ok(applicationService.listApplicants(jobId, stage, branch, principal));
    }

    @PatchMapping("/{id}/stage")
    @PreAuthorize("hasAnyRole('RECRUITER', 'OFFICER', 'ADMIN')")
    public ApiResponse<ApplicationService.ApplicationDto> updateStage(
            @PathVariable String id,
            @Valid @RequestBody ApplicationService.UpdateStageRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        ApplicationService.ApplicationDto updated = applicationService.updateStage(id, request, principal);
        return ApiResponse.ok(updated, "Application updated to " + updated.stage().getWireValue());
    }
}
