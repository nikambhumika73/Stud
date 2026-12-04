package com.studenthelp.backend.placement;

import com.studenthelp.backend.application.Application;
import com.studenthelp.backend.application.ApplicationRepository;
import com.studenthelp.backend.application.PlacementRecorder;
import com.studenthelp.backend.audit.AuditAction;
import com.studenthelp.backend.audit.AuditService;
import com.studenthelp.backend.common.DomainException;
import com.studenthelp.backend.company.CompanyApprovalStatus;
import com.studenthelp.backend.company.CompanyRepository;
import com.studenthelp.backend.iam.UserRole;
import com.studenthelp.backend.job.JobPosting;
import com.studenthelp.backend.job.JobPostingRepository;
import com.studenthelp.backend.job.JobStatus;
import com.studenthelp.backend.security.UserPrincipal;
import com.studenthelp.backend.student.StudentProfile;
import com.studenthelp.backend.student.StudentProfileRepository;
import com.studenthelp.backend.tenant.InstitutionSettings;
import com.studenthelp.backend.tenant.InstitutionSettingsRepository;
import com.studenthelp.backend.tenant.PlacementCycle;
import com.studenthelp.backend.tenant.PlacementCycleRepository;
import com.studenthelp.backend.tenant.TenantContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Service
public class PlacementService implements PlacementRecorder {

    private static final DateTimeFormatter DATE_SHORT =
            DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH).withZone(ZoneId.of("Asia/Kolkata"));

    private final PlacementRecordRepository recordRepository;
    private final PlacementCycleRepository cycleRepository;
    private final StudentProfileRepository studentRepository;
    private final CompanyRepository companyRepository;
    private final JobPostingRepository jobRepository;
    private final ApplicationRepository applicationRepository;
    private final InstitutionSettingsRepository settingsRepository;
    private final AuditService auditService;

    public PlacementService(
            PlacementRecordRepository recordRepository,
            PlacementCycleRepository cycleRepository,
            StudentProfileRepository studentRepository,
            CompanyRepository companyRepository,
            JobPostingRepository jobRepository,
            ApplicationRepository applicationRepository,
            InstitutionSettingsRepository settingsRepository,
            AuditService auditService
    ) {
        this.recordRepository = recordRepository;
        this.cycleRepository = cycleRepository;
        this.studentRepository = studentRepository;
        this.companyRepository = companyRepository;
        this.jobRepository = jobRepository;
        this.applicationRepository = applicationRepository;
        this.settingsRepository = settingsRepository;
        this.auditService = auditService;
    }

    @Override
    @Transactional
    public void recordVerifiedPlacement(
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
    ) {
        if (recordRepository.findByInstitutionIdAndStudentIdAndJobId(institutionId, studentId, jobId).isPresent()) {
            return;
        }
        PlacementRecord rec = new PlacementRecord();
        rec.setId("plc-" + UUID.randomUUID().toString().substring(0, 8));
        rec.setInstitutionId(institutionId);
        rec.setCycleName(cycleName);
        rec.setStudentId(studentId);
        rec.setStudentName(studentName);
        rec.setBranch(branch);
        rec.setCompanyId(companyId);
        rec.setCompanyName(companyName);
        rec.setJobId(jobId);
        rec.setJobTitle(jobTitle);
        rec.setPackageLpa(packageLpa);
        rec.setOutcome("Placed (Verified)");
        rec.setVerifiedBy(verifiedBy);
        rec.setVerifiedAt(Instant.now());
        recordRepository.save(rec);
    }

    @Transactional(readOnly = true)
    public DashboardMetricsDto getDashboard(String cycle) {
        String tenantId = TenantContext.getInstitutionId();
        String cycleName = resolveCycleName(tenantId, cycle);

        List<PlacementRecord> records = recordRepository
                .findByInstitutionIdAndCycleNameOrderByVerifiedAtDesc(tenantId, cycleName);
        List<StudentProfile> students = studentRepository.findByInstitutionIdOrderByFullNameAsc(tenantId);
        List<JobPosting> cycleJobs = jobRepository.findByInstitutionIdOrderByCreatedAtDesc(tenantId).stream()
                .filter(j -> j.getCycleName().equals(cycleName))
                .toList();

        long approvedCompanies = companyRepository.findByInstitutionIdOrderBySubmittedAtDesc(tenantId).stream()
                .filter(c -> c.getApprovalStatus() == CompanyApprovalStatus.APPROVED)
                .count();
        long activeJobs = cycleJobs.stream().filter(j -> j.getStatus() == JobStatus.PUBLISHED).count();

        int configuredEligible = cycleRepository.findByInstitutionIdAndCycleName(tenantId, cycleName)
                .map(PlacementCycle::getEligibleStudents)
                .orElse(0);
        int verifiedStudents = (int) students.stream().filter(StudentProfile::isVerified).count();
        int denominator = configuredEligible > 0 ? configuredEligible : verifiedStudents;

        int placedCount = (int) records.stream()
                .map(PlacementRecord::getStudentId)
                .distinct()
                .count();

        Double placementPercentage = denominator > 0
                ? BigDecimal.valueOf((placedCount * 100.0) / denominator).setScale(1, RoundingMode.HALF_UP).doubleValue()
                : null;

        List<BigDecimal> validPackages = records.stream()
                .map(PlacementRecord::getPackageLpa)
                .filter(p -> p != null && p.compareTo(BigDecimal.ZERO) > 0)
                .toList();

        Double avgPackageLpa = validPackages.isEmpty()
                ? null
                : validPackages.stream()
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(validPackages.size()), 2, RoundingMode.HALF_UP)
                .doubleValue();

        Double highestPackageLpa = validPackages.isEmpty()
                ? null
                : validPackages.stream().max(Comparator.naturalOrder()).get().doubleValue();

        Map<String, Integer> placedByDept = new LinkedHashMap<>();
        for (PlacementRecord r : records) {
            placedByDept.merge(r.getBranch(), 1, Integer::sum);
        }
        Map<String, Integer> totalByDept = new LinkedHashMap<>();
        for (StudentProfile s : students) {
            totalByDept.merge(s.getBranch(), 1, Integer::sum);
        }
        List<DepartmentBreakdownDto> departments = new ArrayList<>();
        for (String branch : placedByDept.keySet()) {
            int deptPlaced = placedByDept.getOrDefault(branch, 0);
            int deptTotal = Math.max(deptPlaced, totalByDept.getOrDefault(branch, deptPlaced));
            departments.add(new DepartmentBreakdownDto(branch, deptPlaced, deptTotal));
        }

        Map<String, Integer> placedByCompany = new LinkedHashMap<>();
        for (PlacementRecord r : records) {
            placedByCompany.merge(r.getCompanyName(), 1, Integer::sum);
        }
        List<CompanyBreakdownDto> companyBreakdown = placedByCompany.entrySet().stream()
                .map(e -> new CompanyBreakdownDto(e.getKey(), e.getValue()))
                .toList();

        String denominatorRule = settingsRepository.findByInstitutionId(tenantId)
                .map(InstitutionSettings::getPlacementDenominatorRule)
                .orElse("Verified Placed Students / Verified Eligible Cohort");

        return new DashboardMetricsDto(
                cycleName,
                records.isEmpty() && cycleJobs.isEmpty(),
                denominator,
                (int) approvedCompanies,
                (int) activeJobs,
                placedCount,
                placementPercentage,
                denominatorRule,
                avgPackageLpa,
                highestPackageLpa,
                "INR LPA",
                departments,
                companyBreakdown,
                records.stream().map(PlacementRecordDto::from).toList()
        );
    }

    @Transactional(readOnly = true)
    public List<PlacementRecordDto> listRecords(String cycle, String branch) {
        String tenantId = TenantContext.getInstitutionId();
        List<PlacementRecord> list = (cycle == null || cycle.isBlank() || cycle.equalsIgnoreCase("ALL"))
                ? recordRepository.findByInstitutionIdOrderByVerifiedAtDesc(tenantId)
                : recordRepository.findByInstitutionIdAndCycleNameOrderByVerifiedAtDesc(tenantId, cycle.trim());
        String br = branch == null ? "" : branch.trim();
        return list.stream()
                .filter(r -> br.isEmpty() || br.equalsIgnoreCase("ALL") || r.getBranch().equalsIgnoreCase(br))
                .map(PlacementRecordDto::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public CompanyHistoryDto getCompanyHistory(String companyId, UserPrincipal principal) {
        if (principal.getRole() == UserRole.RECRUITER && !companyId.equals(principal.getCompanyId())) {
            throw DomainException.forbidden("Access denied: Recruiters can only view history for their own company.");
        }
        String tenantId = TenantContext.getInstitutionId();
        List<JobPosting> jobs = jobRepository.findByInstitutionIdAndCompanyIdOrderByCreatedAtDesc(tenantId, companyId);
        List<PlacementRecord> outcomes = recordRepository.findByInstitutionIdAndCompanyIdOrderByVerifiedAtDesc(tenantId, companyId);
        return new CompanyHistoryDto(
                companyId,
                jobs.stream().map(j -> new CompanyJobSummary(
                        j.getId(), j.getTitle(), j.getCycleName(), j.getStatus().getWireValue(),
                        j.getPackageLpa() != null ? j.getPackageLpa().doubleValue() : null
                )).toList(),
                outcomes.stream().map(PlacementRecordDto::from).toList()
        );
    }

    @Transactional
    public String exportSummaryCsv(String cycle, String branch, UserPrincipal principal) {
        String tenantId = TenantContext.getInstitutionId();
        String cycleName = resolveCycleName(tenantId, cycle);
        String br = (branch == null || branch.isBlank()) ? "ALL" : branch.trim();
        List<PlacementRecordDto> records = listRecords(cycleName, br);

        StringBuilder sb = new StringBuilder();
        sb.append(csvRow(List.of("Student", "Branch", "Company", "Role", "Package (INR LPA)", "Outcome"))).append('\n');
        for (PlacementRecordDto r : records) {
            sb.append(csvRow(List.of(
                    r.studentName(),
                    r.branch(),
                    r.companyName(),
                    r.jobTitle(),
                    r.packageLpa() != null ? String.format(Locale.ENGLISH, "%.1f", r.packageLpa()) : "Not provided",
                    r.outcome()
            ))).append('\n');
        }

        auditService.record(
                principal.getUserId(),
                principal.actorLabel(),
                AuditAction.EXPORT_REPORT,
                "Cycle " + cycleName + " Placement Summary",
                "Exported " + records.size() + " placement record(s) (Branch filter: " + br + ")"
        );
        return sb.toString();
    }

    @Transactional
    public String exportShortlistCsv(String jobId, UserPrincipal principal) {
        String tenantId = TenantContext.getInstitutionId();
        List<Application> base = principal.getRole() == UserRole.RECRUITER
                ? applicationRepository.findByInstitutionIdAndCompanyIdOrderByAppliedAtDesc(tenantId, principal.getCompanyId())
                : applicationRepository.findByInstitutionIdOrderByAppliedAtDesc(tenantId);

        String jid = (jobId == null || jobId.isBlank()) ? "ALL" : jobId.trim();
        List<Application> rows = base.stream()
                .filter(a -> jid.equalsIgnoreCase("ALL") || a.getJobId().equals(jid))
                .toList();

        StringBuilder sb = new StringBuilder();
        sb.append(csvRow(List.of("Candidate", "University ID", "Branch", "CGPA", "Company", "Role", "Stage", "Applied Date")))
                .append('\n');
        for (Application a : rows) {
            sb.append(csvRow(List.of(
                    a.getStudentName(),
                    a.getStudentRollNo(),
                    a.getStudentBranch(),
                    String.format(Locale.ENGLISH, "%.2f", a.getStudentCgpa()),
                    a.getCompanyName(),
                    a.getJobTitle(),
                    a.getStage().getWireValue(),
                    DATE_SHORT.format(a.getAppliedAt())
            ))).append('\n');
        }

        auditService.record(
                principal.getUserId(),
                principal.actorLabel(),
                AuditAction.EXPORT_REPORT,
                "Applicant Shortlist Export",
                "Exported " + rows.size() + " applicant record(s)"
        );
        return sb.toString();
    }

    private String resolveCycleName(String tenantId, String requestedCycle) {
        if (requestedCycle != null && !requestedCycle.isBlank()) {
            return requestedCycle.trim();
        }
        return cycleRepository.findByInstitutionIdOrderByCycleNameDesc(tenantId).stream()
                .filter(c -> "ACTIVE".equalsIgnoreCase(c.getStatus()))
                .map(PlacementCycle::getCycleName)
                .findFirst()
                .orElse("2026–27");
    }

    private String csvRow(List<String> cells) {
        return cells.stream()
                .map(val -> "\"" + String.valueOf(val == null ? "" : val).replace("\"", "\"\"") + "\"")
                .reduce((a, b) -> a + "," + b)
                .orElse("");
    }

    public record DepartmentBreakdownDto(String branch, int placed, int total) {
    }

    public record CompanyBreakdownDto(String companyName, int placedCount) {
    }

    public record PlacementRecordDto(
            String id,
            String studentName,
            String branch,
            String companyName,
            String jobTitle,
            Double packageLpa,
            String outcome,
            String cycle
    ) {
        public static PlacementRecordDto from(PlacementRecord r) {
            return new PlacementRecordDto(
                    r.getId(),
                    r.getStudentName(),
                    r.getBranch(),
                    r.getCompanyName(),
                    r.getJobTitle(),
                    r.getPackageLpa() != null ? r.getPackageLpa().doubleValue() : null,
                    r.getOutcome(),
                    r.getCycleName()
            );
        }
    }

    public record DashboardMetricsDto(
            String cycle,
            boolean empty,
            int eligibleStudents,
            int approvedCompanies,
            int activeJobs,
            int placedStudents,
            Double placementPercentage,
            String denominatorRule,
            Double avgPackageLpa,
            Double highestPackageLpa,
            String packageUnit,
            List<DepartmentBreakdownDto> departments,
            List<CompanyBreakdownDto> companyBreakdown,
            List<PlacementRecordDto> placementRecords
    ) {
    }

    public record CompanyJobSummary(String id, String title, String cycle, String status, Double packageLpa) {
    }

    public record CompanyHistoryDto(
            String companyId,
            List<CompanyJobSummary> jobs,
            List<PlacementRecordDto> placementOutcomes
    ) {
    }
}
