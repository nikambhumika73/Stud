package com.studenthelp.backend.job;

import com.studenthelp.backend.audit.AuditAction;
import com.studenthelp.backend.audit.AuditService;
import com.studenthelp.backend.common.DomainException;
import com.studenthelp.backend.company.Company;
import com.studenthelp.backend.company.CompanyApprovalStatus;
import com.studenthelp.backend.company.CompanyRepository;
import com.studenthelp.backend.eligibility.EligibilityService;
import com.studenthelp.backend.iam.UserRole;
import com.studenthelp.backend.notification.NotificationService;
import com.studenthelp.backend.security.UserPrincipal;
import com.studenthelp.backend.student.StudentProfile;
import com.studenthelp.backend.student.StudentProfileRepository;
import com.studenthelp.backend.tenant.TenantContext;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class JobService {

    private static final DateTimeFormatter DISPLAY_DATE = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter SHORT_INPUT_DATE = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH);

    private final JobPostingRepository jobRepository;
    private final CompanyRepository companyRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final EligibilityService eligibilityService;
    private final NotificationService notificationService;
    private final AuditService auditService;
    private final ObjectMapper objectMapper;

    public JobService(
            JobPostingRepository jobRepository,
            CompanyRepository companyRepository,
            StudentProfileRepository studentProfileRepository,
            EligibilityService eligibilityService,
            NotificationService notificationService,
            AuditService auditService,
            ObjectMapper objectMapper
    ) {
        this.jobRepository = jobRepository;
        this.companyRepository = companyRepository;
        this.studentProfileRepository = studentProfileRepository;
        this.eligibilityService = eligibilityService;
        this.notificationService = notificationService;
        this.auditService = auditService;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public List<JobPostingDto> listJobs(
            String search,
            JobStatus status,
            String branch,
            String cycle,
            String companyId,
            UserPrincipal principal
    ) {
        String tenantId = TenantContext.getInstitutionId();
        List<JobPosting> raw = (principal.getRole() == UserRole.RECRUITER && principal.getCompanyId() != null)
                ? jobRepository.findByInstitutionIdAndCompanyIdOrderByCreatedAtDesc(tenantId, principal.getCompanyId())
                : jobRepository.findByInstitutionIdOrderByCreatedAtDesc(tenantId);

        StudentProfile student = principal.getRole() == UserRole.STUDENT
                ? studentProfileRepository.findByInstitutionIdAndUserId(tenantId, principal.getUserId()).orElse(null)
                : null;

        String q = search == null ? "" : search.trim().toLowerCase();
        String br = branch == null ? "" : branch.trim().toLowerCase();
        String cyc = cycle == null ? "" : cycle.trim();

        return raw.stream()
                .filter(j -> status == null || j.getStatus() == status)
                .filter(j -> cyc.isEmpty() || cyc.equalsIgnoreCase("ALL") || j.getCycleName().equals(cyc))
                .filter(j -> companyId == null || companyId.isBlank() || j.getCompanyId().equals(companyId))
                .filter(j -> q.isEmpty()
                        || j.getTitle().toLowerCase().contains(q)
                        || j.getCompanyName().toLowerCase().contains(q)
                        || j.getLocation().toLowerCase().contains(q))
                .filter(j -> {
                    if (br.isEmpty() || br.equals("all")) {
                        return true;
                    }
                    List<String> branches = eligibilityService.parseBranches(j.getEligibleBranchesJson());
                    return branches.stream().anyMatch(b -> b.equalsIgnoreCase("All Branches") || b.equalsIgnoreCase(br));
                })
                .map(j -> toDto(j, student))
                .toList();
    }

    @Transactional(readOnly = true)
    public JobPostingDto getJob(String jobId, UserPrincipal principal) {
        String tenantId = TenantContext.getInstitutionId();
        JobPosting job = jobRepository.findByInstitutionIdAndId(tenantId, jobId)
                .orElseThrow(() -> DomainException.notFound("Job posting not found."));
        if (principal.getRole() == UserRole.RECRUITER && !job.getCompanyId().equals(principal.getCompanyId())) {
            throw DomainException.forbidden("Access denied: cannot view another company's internal job draft.");
        }
        StudentProfile student = principal.getRole() == UserRole.STUDENT
                ? studentProfileRepository.findByInstitutionIdAndUserId(tenantId, principal.getUserId()).orElse(null)
                : null;
        return toDto(job, student);
    }

    @Transactional(readOnly = true)
    public EligibilityService.EligibilityResult checkEligibility(String jobId, UserPrincipal principal) {
        String tenantId = TenantContext.getInstitutionId();
        JobPosting job = jobRepository.findByInstitutionIdAndId(tenantId, jobId)
                .orElseThrow(() -> DomainException.notFound("Job posting not found."));
        StudentProfile student = studentProfileRepository.findByInstitutionIdAndUserId(tenantId, principal.getUserId())
                .orElseThrow(() -> DomainException.notFound("Student profile not found."));
        return eligibilityService.evaluate(job, student);
    }

    @Transactional
    public JobPostingDto createOrUpdateJob(String existingId, SaveJobRequest request, UserPrincipal principal) {
        String tenantId = TenantContext.getInstitutionId();
        String targetCompanyId = principal.getRole() == UserRole.RECRUITER
                ? principal.getCompanyId()
                : request.companyId();

        if (principal.getRole() == UserRole.RECRUITER
                && request.companyId() != null
                && !request.companyId().isBlank()
                && !request.companyId().equals(principal.getCompanyId())) {
            throw DomainException.forbidden("Access denied: Recruiters can only publish jobs for their assigned company.");
        }
        if (targetCompanyId == null || targetCompanyId.isBlank()) {
            throw DomainException.badRequest("Company ID is required.");
        }

        Company company = companyRepository.findByInstitutionIdAndId(tenantId, targetCompanyId)
                .orElseThrow(() -> DomainException.notFound("Selected company not found."));

        if (company.getApprovalStatus() != CompanyApprovalStatus.APPROVED) {
            throw DomainException.policyViolation(
                    "COMPANY_NOT_APPROVED",
                    company.getName() + " is " + company.getApprovalStatus().getWireValue()
                            + ". Only approved companies can publish openings."
            );
        }

        if (request.packageLpa() != null && request.packageLpa().compareTo(BigDecimal.ZERO) <= 0) {
            throw DomainException.badRequest("Salary package must be positive when provided.");
        }

        LocalDate deadline = parseDeadline(request.deadline());
        List<String> branches = (request.eligibleBranches() == null || request.eligibleBranches().isEmpty())
                ? List.of("All Branches")
                : request.eligibleBranches().stream().map(String::trim).filter(s -> !s.isEmpty()).toList();

        JobPosting job;
        boolean isNew = existingId == null || existingId.isBlank();
        if (!isNew) {
            job = jobRepository.findByInstitutionIdAndId(tenantId, existingId)
                    .orElseThrow(() -> DomainException.notFound("Job posting not found."));
            if (principal.getRole() == UserRole.RECRUITER && !job.getCompanyId().equals(principal.getCompanyId())) {
                throw DomainException.forbidden("Access denied: Cannot edit another company's job posting.");
            }
        } else {
            job = new JobPosting();
            job.setId("job-" + UUID.randomUUID().toString().substring(0, 8));
            job.setInstitutionId(tenantId);
            job.setCreatedAt(Instant.now());
        }

        job.setCompanyId(company.getId());
        job.setCompanyName(company.getName().replace(" Pvt. Ltd.", ""));
        job.setCompanyCode(company.getShortCode());
        job.setTitle(request.title().trim());
        job.setLocation(request.location() != null && !request.location().isBlank()
                ? request.location().trim()
                : company.getHeadquarters().split(",")[0].trim());
        job.setEmploymentType(request.employmentType() != null && !request.employmentType().isBlank()
                ? request.employmentType().trim()
                : "Full-Time");
        job.setPackageLpa(request.packageLpa() != null
                ? request.packageLpa().setScale(2, RoundingMode.HALF_UP)
                : null);
        job.setMinCgpa(request.minCgpa().setScale(2, RoundingMode.HALF_UP));
        job.setMaxBacklogs(request.maxBacklogs());
        job.setEligibleBranchesJson(writeBranches(branches));
        job.setDeadline(deadline);
        job.setStatus(request.status() != null ? request.status() : JobStatus.PUBLISHED);
        job.setDescription(request.description().trim());
        job.setCycleName(request.cycle() != null && !request.cycle().isBlank() ? request.cycle().trim() : "2026–27");
        job.setUpdatedAt(Instant.now());

        JobPosting saved = jobRepository.save(job);

        if (saved.getStatus() == JobStatus.PUBLISHED) {
            String pkgLabel = saved.getPackageLpa() != null
                    ? "INR " + saved.getPackageLpa().stripTrailingZeros().toPlainString() + " LPA"
                    : "Package not disclosed";
            notificationService.notifyAllActiveStudents(
                    "New Opening: " + saved.getTitle(),
                    saved.getCompanyName() + " posted " + saved.getTitle() + " (" + pkgLabel + ").",
                    "job-opportunities"
            );
        }

        auditService.record(
                principal.getUserId(),
                principal.actorLabel(),
                AuditAction.PUBLISH_JOB,
                saved.getCompanyName() + " — " + saved.getTitle(),
                "Min CGPA " + saved.getMinCgpa() + ", Branches: " + String.join(", ", branches)
        );
        return toDto(saved, null);
    }

    @Transactional
    public JobPostingDto updateJobStatus(String jobId, UpdateJobStatusRequest request, UserPrincipal principal) {
        String tenantId = TenantContext.getInstitutionId();
        JobPosting job = jobRepository.findByInstitutionIdAndId(tenantId, jobId)
                .orElseThrow(() -> DomainException.notFound("Job posting not found."));
        if (principal.getRole() == UserRole.RECRUITER && !job.getCompanyId().equals(principal.getCompanyId())) {
            throw DomainException.forbidden("Access denied: Cannot modify openings for another company.");
        }
        JobStatus previous = job.getStatus();
        JobStatus next = (request != null && request.status() != null)
                ? request.status()
                : (previous == JobStatus.PUBLISHED ? JobStatus.CLOSED : JobStatus.PUBLISHED);

        job.setStatus(next);
        job.setUpdatedAt(Instant.now());
        JobPosting saved = jobRepository.save(job);

        auditService.record(
                principal.getUserId(),
                principal.actorLabel(),
                next == JobStatus.CLOSED || next == JobStatus.ARCHIVED ? AuditAction.CLOSE_JOB : AuditAction.PUBLISH_JOB,
                saved.getCompanyName() + " — " + saved.getTitle(),
                "Job status changed from " + previous.getWireValue() + " to " + next.getWireValue()
        );
        return toDto(saved, null);
    }

    public JobPostingDto toDto(JobPosting j, StudentProfile student) {
        List<String> branches = eligibilityService.parseBranches(j.getEligibleBranchesJson());
        EligibilityService.EligibilityResult elig = student != null ? eligibilityService.evaluate(j, student) : null;
        return new JobPostingDto(
                j.getId(),
                j.getCompanyId(),
                j.getCompanyName(),
                j.getCompanyCode(),
                j.getTitle(),
                j.getLocation(),
                j.getEmploymentType(),
                j.getPackageLpa() != null ? j.getPackageLpa().doubleValue() : null,
                j.getMinCgpa().doubleValue(),
                j.getMaxBacklogs(),
                branches,
                DISPLAY_DATE.format(j.getDeadline()),
                eligibilityService.isClosingSoon(j),
                j.getStatus(),
                j.getDescription(),
                j.getBadgeTone(),
                j.getCycleName(),
                elig
        );
    }

    private LocalDate parseDeadline(String raw) {
        String trimmed = raw.trim();
        try {
            return LocalDate.parse(trimmed, DateTimeFormatter.ISO_LOCAL_DATE);
        } catch (DateTimeParseException ignored) {
        }
        try {
            return LocalDate.parse(trimmed, SHORT_INPUT_DATE);
        } catch (DateTimeParseException ex) {
            throw DomainException.badRequest("Invalid deadline date format. Use YYYY-MM-DD or DD MMM YYYY.");
        }
    }

    private String writeBranches(List<String> branches) {
        try {
            return objectMapper.writeValueAsString(branches);
        } catch (Exception ex) {
            return "[\"All Branches\"]";
        }
    }

    public record SaveJobRequest(
            String companyId,
            @NotBlank @Size(min = 2, max = 180) String title,
            @Size(max = 120) String location,
            @Size(max = 40) String employmentType,
            BigDecimal packageLpa,
            @NotNull @DecimalMin("0.00") @DecimalMax("10.00") BigDecimal minCgpa,
            @NotNull @Min(0) @Max(50) Integer maxBacklogs,
            List<String> eligibleBranches,
            @NotBlank String deadline,
            @NotBlank @Size(max = 4000) String description,
            JobStatus status,
            String cycle
    ) {
    }

    public record UpdateJobStatusRequest(JobStatus status) {
    }

    public record JobPostingDto(
            String id,
            String companyId,
            String companyName,
            String companyCode,
            String title,
            String location,
            String employmentType,
            Double packageLpa,
            double minCgpa,
            int maxBacklogs,
            List<String> eligibleBranches,
            String deadline,
            boolean closingSoon,
            JobStatus status,
            String description,
            String badgeTone,
            String cycle,
            EligibilityService.EligibilityResult eligibility
    ) {
    }
}
