package com.studenthelp.backend.application;

import com.studenthelp.backend.audit.AuditAction;
import com.studenthelp.backend.audit.AuditService;
import com.studenthelp.backend.common.DomainException;
import com.studenthelp.backend.eligibility.EligibilityService;
import com.studenthelp.backend.iam.UserRole;
import com.studenthelp.backend.job.JobPosting;
import com.studenthelp.backend.job.JobPostingRepository;
import com.studenthelp.backend.notification.NotificationService;
import com.studenthelp.backend.security.UserPrincipal;
import com.studenthelp.backend.student.RecruiterResumeAccessPolicy;
import com.studenthelp.backend.student.Resume;
import com.studenthelp.backend.student.ResumeRepository;
import com.studenthelp.backend.student.StudentProfile;
import com.studenthelp.backend.student.StudentProfileRepository;
import com.studenthelp.backend.tenant.InstitutionSettings;
import com.studenthelp.backend.tenant.InstitutionSettingsRepository;
import com.studenthelp.backend.tenant.TenantContext;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

@Service
public class ApplicationService implements RecruiterResumeAccessPolicy {

    private static final DateTimeFormatter DATE_SHORT =
            DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH).withZone(ZoneId.of("Asia/Kolkata"));
    private static final DateTimeFormatter TIMESTAMP_IST =
            DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm 'IST'", Locale.ENGLISH).withZone(ZoneId.of("Asia/Kolkata"));

    private final ApplicationRepository applicationRepository;
    private final ApplicationStatusHistoryRepository historyRepository;
    private final JobPostingRepository jobRepository;
    private final StudentProfileRepository studentRepository;
    private final ResumeRepository resumeRepository;
    private final InstitutionSettingsRepository settingsRepository;
    private final EligibilityService eligibilityService;
    private final PlacementRecorder placementRecorder;
    private final NotificationService notificationService;
    private final AuditService auditService;

    public ApplicationService(
            ApplicationRepository applicationRepository,
            ApplicationStatusHistoryRepository historyRepository,
            JobPostingRepository jobRepository,
            StudentProfileRepository studentRepository,
            ResumeRepository resumeRepository,
            InstitutionSettingsRepository settingsRepository,
            EligibilityService eligibilityService,
            PlacementRecorder placementRecorder,
            NotificationService notificationService,
            AuditService auditService
    ) {
        this.applicationRepository = applicationRepository;
        this.historyRepository = historyRepository;
        this.jobRepository = jobRepository;
        this.studentRepository = studentRepository;
        this.resumeRepository = resumeRepository;
        this.settingsRepository = settingsRepository;
        this.eligibilityService = eligibilityService;
        this.placementRecorder = placementRecorder;
        this.notificationService = notificationService;
        this.auditService = auditService;
    }

    @Override
    @Transactional(readOnly = true)
    public boolean canRecruiterAccessStudentResume(String institutionId, String companyId, String studentId) {
        if (companyId == null || companyId.isBlank()) {
            return false;
        }
        return applicationRepository.existsByInstitutionIdAndCompanyIdAndStudentId(institutionId, companyId, studentId);
    }

    @Transactional
    public ApplicationDto submitApplication(SubmitApplicationRequest request, UserPrincipal principal) {
        String tenantId = TenantContext.getInstitutionId();
        StudentProfile student = studentRepository.findByInstitutionIdAndUserId(tenantId, principal.getUserId())
                .orElseThrow(() -> DomainException.notFound("Student profile not found."));
        JobPosting job = jobRepository.findByInstitutionIdAndId(tenantId, request.jobId().trim())
                .orElseThrow(() -> DomainException.notFound("Opportunity not found."));

        Optional<Application> existing = applicationRepository
                .findByInstitutionIdAndStudentIdAndJobId(tenantId, student.getId(), job.getId());
        if (existing.isPresent()) {
            throw DomainException.conflict(
                    "Already applied to " + job.getTitle() + " (" + existing.get().getStage().getWireValue() + ")."
            );
        }

        EligibilityService.EligibilityResult eligibility = eligibilityService.evaluate(job, student);
        if (!eligibility.eligible()) {
            throw DomainException.policyViolation(
                    "ELIGIBILITY_FAILED",
                    "Eligibility check failed: " + eligibility.reason()
            );
        }

        Resume activeResume = resumeRepository
                .findFirstByInstitutionIdAndStudentIdAndActiveTrueOrderByUploadedAtDesc(tenantId, student.getId())
                .orElse(null);

        String resumeFileName = activeResume != null ? activeResume.getFileName() : "Profile_Summary.pdf";
        Instant now = Instant.now();
        String nowShort = DATE_SHORT.format(now);

        Application app = new Application();
        app.setId("app-" + UUID.randomUUID().toString().substring(0, 8));
        app.setInstitutionId(tenantId);
        app.setJobId(job.getId());
        app.setStudentId(student.getId());
        app.setStudentUserId(principal.getUserId());
        app.setCompanyId(job.getCompanyId());
        app.setResumeId(activeResume != null ? activeResume.getId() : null);
        app.setResumeFileName(resumeFileName);
        app.setStudentName(student.getFullName());
        app.setStudentRollNo(student.getRollNo());
        app.setStudentCgpa(student.getCgpa());
        app.setStudentBranch(student.getBranch());
        app.setCompanyName(job.getCompanyName());
        app.setJobTitle(job.getTitle());
        app.setLocation(job.getLocation());
        app.setPackageLpa(job.getPackageLpa());
        app.setCycleName(job.getCycleName());
        app.setStage(ApplicationStage.APPLIED);
        app.setStatusNote("Submitted " + nowShort + " • Under recruiter review");
        app.setAppliedAt(now);
        app.setUpdatedAt(now);

        Application saved = applicationRepository.save(app);

        ApplicationStatusHistory history = new ApplicationStatusHistory();
        history.setId("ash-" + UUID.randomUUID().toString().substring(0, 8));
        history.setInstitutionId(tenantId);
        history.setApplicationId(saved.getId());
        history.setStage(ApplicationStage.APPLIED);
        history.setActor(principal.actorLabel());
        history.setChangedAt(now);
        historyRepository.save(history);

        notificationService.notifyUser(
                principal.getUserId(),
                "Application submitted: " + job.getTitle(),
                "Your application for " + job.getCompanyName() + " using " + resumeFileName + " is confirmed.",
                "my-applications"
        );

        auditService.record(
                principal.getUserId(),
                principal.actorLabel(),
                AuditAction.SUBMIT_APPLICATION,
                job.getCompanyName() + " — " + job.getTitle(),
                student.getFullName() + " (" + student.getRollNo() + ") applied with " + resumeFileName
        );
        return toDto(saved);
    }

    @Transactional(readOnly = true)
    public List<ApplicationDto> listMyApplications(UserPrincipal principal) {
        String tenantId = TenantContext.getInstitutionId();
        StudentProfile student = studentRepository.findByInstitutionIdAndUserId(tenantId, principal.getUserId())
                .orElseThrow(() -> DomainException.notFound("Student profile not found."));
        return applicationRepository
                .findByInstitutionIdAndStudentIdOrderByAppliedAtDesc(tenantId, student.getId())
                .stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional
    public void withdrawApplication(String applicationId, UserPrincipal principal) {
        String tenantId = TenantContext.getInstitutionId();
        boolean allowWithdrawal = settingsRepository.findByInstitutionId(tenantId)
                .map(InstitutionSettings::isAllowApplicationWithdrawal)
                .orElse(true);
        if (!allowWithdrawal) {
            throw DomainException.policyViolation(
                    "WITHDRAWAL_DISABLED",
                    "Application withdrawal is disabled by institutional policy."
            );
        }

        StudentProfile student = studentRepository.findByInstitutionIdAndUserId(tenantId, principal.getUserId())
                .orElseThrow(() -> DomainException.notFound("Student profile not found."));
        Application app = applicationRepository.findByInstitutionIdAndId(tenantId, applicationId)
                .orElseThrow(() -> DomainException.notFound("Application record not found."));

        if (!app.getStudentId().equals(student.getId())) {
            throw DomainException.forbidden("You can only withdraw your own applications.");
        }
        if (app.getStage() != ApplicationStage.APPLIED) {
            throw DomainException.policyViolation(
                    "WITHDRAWAL_LOCKED",
                    "Cannot withdraw after application reaches " + app.getStage().getWireValue() + " stage."
            );
        }

        List<ApplicationStatusHistory> history =
                historyRepository.findByInstitutionIdAndApplicationIdOrderByChangedAtAsc(tenantId, app.getId());
        historyRepository.deleteAll(history);
        applicationRepository.delete(app);

        auditService.record(
                principal.getUserId(),
                principal.actorLabel(),
                AuditAction.WITHDRAW_APPLICATION,
                app.getCompanyName() + " — " + app.getJobTitle(),
                student.getFullName() + " (" + student.getRollNo() + ") withdrew application " + app.getId()
        );
    }

    @Transactional(readOnly = true)
    public List<ApplicationDto> listApplicants(String jobId, ApplicationStage stage, String branch, UserPrincipal principal) {
        String tenantId = TenantContext.getInstitutionId();
        List<Application> base;
        if (principal.getRole() == UserRole.RECRUITER) {
            if (principal.getCompanyId() == null) {
                return List.of();
            }
            base = applicationRepository.findByInstitutionIdAndCompanyIdOrderByAppliedAtDesc(tenantId, principal.getCompanyId());
        } else {
            base = applicationRepository.findByInstitutionIdOrderByAppliedAtDesc(tenantId);
        }

        String jid = jobId == null ? "" : jobId.trim();
        String br = branch == null ? "" : branch.trim();
        return base.stream()
                .filter(a -> jid.isEmpty() || jid.equalsIgnoreCase("ALL") || a.getJobId().equals(jid))
                .filter(a -> stage == null || a.getStage() == stage)
                .filter(a -> br.isEmpty() || br.equalsIgnoreCase("ALL") || a.getStudentBranch().equalsIgnoreCase(br))
                .map(this::toDto)
                .toList();
    }

    @Transactional
    public ApplicationDto updateStage(String applicationId, UpdateStageRequest request, UserPrincipal principal) {
        String tenantId = TenantContext.getInstitutionId();
        Application app = applicationRepository.findByInstitutionIdAndId(tenantId, applicationId)
                .orElseThrow(() -> DomainException.notFound("Application record not found."));

        if (principal.getRole() == UserRole.RECRUITER) {
            if (!app.getCompanyId().equals(principal.getCompanyId())) {
                throw DomainException.forbidden("Access denied: Recruiters cannot modify applications for another company.");
            }
            if (app.getStage() == ApplicationStage.SELECTED) {
                throw DomainException.forbidden(
                        "Final verified outcome is locked and can only be modified by a Placement Officer."
                );
            }
            if (request.stage() == ApplicationStage.SELECTED) {
                throw DomainException.forbidden(
                        "Policy check: Recruiters can shortlist or reject; Placement Officers verify final Selected outcomes."
                );
            }
        }

        Instant now = Instant.now();
        String nowShort = DATE_SHORT.format(now);
        String actor = principal.actorLabel();
        ApplicationStage nextStage = request.stage();

        String defaultNote = switch (nextStage) {
            case APPLIED -> "Submitted " + DATE_SHORT.format(app.getAppliedAt()) + " • Under recruiter review";
            case SHORTLISTED -> "Shortlisted on " + nowShort + " by " + actor;
            case SELECTED -> "Selected! Verified placement outcome recorded on " + nowShort;
            case REJECTED -> "Closed on " + nowShort + " • Not selected";
        };
        String note = request.note() != null && !request.note().isBlank() ? request.note().trim() : defaultNote;

        app.setStage(nextStage);
        app.setStatusNote(note);
        app.setUpdatedAt(now);
        Application saved = applicationRepository.save(app);

        ApplicationStatusHistory entry = new ApplicationStatusHistory();
        entry.setId("ash-" + UUID.randomUUID().toString().substring(0, 8));
        entry.setInstitutionId(tenantId);
        entry.setApplicationId(saved.getId());
        entry.setStage(nextStage);
        entry.setActor(actor);
        entry.setNote(request.note() != null && !request.note().isBlank() ? request.note().trim() : null);
        entry.setChangedAt(now);
        historyRepository.save(entry);

        if (nextStage == ApplicationStage.SELECTED) {
            placementRecorder.recordVerifiedPlacement(
                    tenantId,
                    saved.getCycleName(),
                    saved.getStudentId(),
                    saved.getStudentName(),
                    saved.getStudentBranch(),
                    saved.getCompanyId(),
                    saved.getCompanyName(),
                    saved.getJobId(),
                    saved.getJobTitle(),
                    saved.getPackageLpa(),
                    actor
            );
        }

        notificationService.notifyUser(
                saved.getStudentUserId(),
                "Application update: " + saved.getJobTitle(),
                saved.getCompanyName() + " updated your application status to " + nextStage.getWireValue() + ".",
                "my-applications"
        );

        auditService.record(
                principal.getUserId(),
                actor,
                AuditAction.UPDATE_STATUS,
                "Application " + saved.getId() + " → " + nextStage.getWireValue(),
                saved.getStudentName() + " (" + saved.getStudentRollNo() + ") for "
                        + saved.getCompanyName() + " • " + saved.getJobTitle()
        );
        return toDto(saved);
    }

    public ApplicationDto toDto(Application a) {
        List<StatusHistoryEntryDto> history = historyRepository
                .findByInstitutionIdAndApplicationIdOrderByChangedAtAsc(a.getInstitutionId(), a.getId())
                .stream()
                .map(h -> new StatusHistoryEntryDto(
                        h.getStage(),
                        h.getActor(),
                        TIMESTAMP_IST.format(h.getChangedAt()),
                        h.getNote()
                ))
                .toList();

        return new ApplicationDto(
                a.getId(),
                a.getJobId(),
                a.getStudentId(),
                a.getStudentName(),
                a.getStudentRollNo(),
                a.getStudentCgpa().doubleValue(),
                a.getStudentBranch(),
                a.getResumeFileName(),
                a.getCompanyId(),
                a.getCompanyName(),
                a.getJobTitle(),
                a.getLocation(),
                a.getPackageLpa() != null ? a.getPackageLpa().doubleValue() : null,
                DATE_SHORT.format(a.getAppliedAt()),
                a.getStage(),
                a.getStatusNote(),
                history,
                a.getCycleName()
        );
    }

    public record SubmitApplicationRequest(@NotBlank String jobId) {
    }

    public record UpdateStageRequest(
            @NotNull ApplicationStage stage,
            @Size(max = 500) String note
    ) {
    }

    public record StatusHistoryEntryDto(
            ApplicationStage stage,
            String actor,
            String timestamp,
            String note
    ) {
    }

    public record ApplicationDto(
            String id,
            String jobId,
            String studentId,
            String studentName,
            String studentRollNo,
            double studentCgpa,
            String studentBranch,
            String resumeFileName,
            String companyId,
            String companyName,
            String jobTitle,
            String location,
            Double packageLpa,
            String appliedDate,
            ApplicationStage stage,
            String statusNote,
            List<StatusHistoryEntryDto> history,
            String cycle
    ) {
    }
}
