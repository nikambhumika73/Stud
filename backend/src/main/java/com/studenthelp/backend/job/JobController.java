package com.studenthelp.backend.job;

import com.studenthelp.backend.common.ApiResponse;
import com.studenthelp.backend.eligibility.EligibilityService;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/jobs")
public class JobController {

    private final JobService jobService;

    public JobController(JobService jobService) {
        this.jobService = jobService;
    }

    @GetMapping
    public ApiResponse<List<JobService.JobPostingDto>> listJobs(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) JobStatus status,
            @RequestParam(required = false) String branch,
            @RequestParam(required = false) String cycle,
            @RequestParam(required = false) String companyId,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ApiResponse.ok(jobService.listJobs(search, status, branch, cycle, companyId, principal));
    }

    @GetMapping("/{id}")
    public ApiResponse<JobService.JobPostingDto> getJob(
            @PathVariable String id,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ApiResponse.ok(jobService.getJob(id, principal));
    }

    @GetMapping("/{id}/eligibility")
    @PreAuthorize("hasRole('STUDENT')")
    public ApiResponse<EligibilityService.EligibilityResult> checkEligibility(
            @PathVariable String id,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ApiResponse.ok(jobService.checkEligibility(id, principal));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('RECRUITER', 'OFFICER', 'ADMIN')")
    public ResponseEntity<ApiResponse<JobService.JobPostingDto>> createJob(
            @Valid @RequestBody JobService.SaveJobRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        JobService.JobPostingDto created = jobService.createOrUpdateJob(null, request, principal);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(created, "Job posting published to eligible students"));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('RECRUITER', 'OFFICER', 'ADMIN')")
    public ApiResponse<JobService.JobPostingDto> updateJob(
            @PathVariable String id,
            @Valid @RequestBody JobService.SaveJobRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ApiResponse.ok(jobService.createOrUpdateJob(id, request, principal), "Job posting updated");
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('RECRUITER', 'OFFICER', 'ADMIN')")
    public ApiResponse<JobService.JobPostingDto> updateStatus(
            @PathVariable String id,
            @RequestBody(required = false) JobService.UpdateJobStatusRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ApiResponse.ok(jobService.updateJobStatus(id, request, principal), "Job status updated");
    }
}
