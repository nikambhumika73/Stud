package com.studenthelp.backend.placement;

import com.studenthelp.backend.common.ApiResponse;
import com.studenthelp.backend.security.UserPrincipal;
import com.studenthelp.backend.tenant.TenantService;
import jakarta.validation.Valid;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class PlacementController {

    private final PlacementService placementService;
    private final TenantService tenantService;

    public PlacementController(PlacementService placementService, TenantService tenantService) {
        this.placementService = placementService;
        this.tenantService = tenantService;
    }

    @GetMapping("/placements/cycles")
    public ApiResponse<List<TenantService.PlacementCycleDto>> listCycles() {
        return ApiResponse.ok(tenantService.listCycles());
    }

    @PostMapping("/placements/cycles")
    @PreAuthorize("hasAnyRole('OFFICER', 'ADMIN')")
    public ResponseEntity<ApiResponse<TenantService.PlacementCycleDto>> createCycle(
            @Valid @RequestBody TenantService.CreateCycleRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(tenantService.createCycle(request), "Placement cycle created"));
    }

    @GetMapping("/placements/dashboard")
    @PreAuthorize("hasAnyRole('OFFICER', 'ADMIN')")
    public ApiResponse<PlacementService.DashboardMetricsDto> dashboard(
            @RequestParam(required = false) String cycle
    ) {
        return ApiResponse.ok(placementService.getDashboard(cycle));
    }

    @GetMapping("/placements/records")
    @PreAuthorize("hasAnyRole('OFFICER', 'ADMIN')")
    public ApiResponse<List<PlacementService.PlacementRecordDto>> records(
            @RequestParam(required = false) String cycle,
            @RequestParam(required = false) String branch
    ) {
        return ApiResponse.ok(placementService.listRecords(cycle, branch));
    }

    @GetMapping("/companies/{id}/history")
    @PreAuthorize("hasAnyRole('RECRUITER', 'OFFICER', 'ADMIN')")
    public ApiResponse<PlacementService.CompanyHistoryDto> companyHistory(
            @PathVariable String id,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ApiResponse.ok(placementService.getCompanyHistory(id, principal));
    }

    @GetMapping("/placements/reports/summary.csv")
    @PreAuthorize("hasAnyRole('OFFICER', 'ADMIN')")
    public ResponseEntity<byte[]> exportSummaryCsv(
            @RequestParam(required = false) String cycle,
            @RequestParam(required = false) String branch,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        String csv = placementService.exportSummaryCsv(cycle, branch, principal);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType("text/csv; charset=utf-8"));
        headers.setContentDisposition(ContentDisposition.attachment()
                .filename("studenthelp-placement-report.csv", StandardCharsets.UTF_8)
                .build());
        return ResponseEntity.ok().headers(headers).body(csv.getBytes(StandardCharsets.UTF_8));
    }

    @GetMapping("/placements/reports/shortlist.csv")
    @PreAuthorize("hasAnyRole('RECRUITER', 'OFFICER', 'ADMIN')")
    public ResponseEntity<byte[]> exportShortlistCsv(
            @RequestParam(required = false) String jobId,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        String csv = placementService.exportShortlistCsv(jobId, principal);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType("text/csv; charset=utf-8"));
        headers.setContentDisposition(ContentDisposition.attachment()
                .filename("studenthelp-applicants-shortlist.csv", StandardCharsets.UTF_8)
                .build());
        return ResponseEntity.ok().headers(headers).body(csv.getBytes(StandardCharsets.UTF_8));
    }
}
