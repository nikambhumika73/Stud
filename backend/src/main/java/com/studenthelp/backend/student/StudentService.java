package com.studenthelp.backend.student;

import com.studenthelp.backend.audit.AuditAction;
import com.studenthelp.backend.audit.AuditService;
import com.studenthelp.backend.common.DomainException;
import com.studenthelp.backend.iam.StudentProvisioner;
import com.studenthelp.backend.iam.UserRole;
import com.studenthelp.backend.security.UserPrincipal;
import com.studenthelp.backend.tenant.InstitutionSettings;
import com.studenthelp.backend.tenant.InstitutionSettingsRepository;
import com.studenthelp.backend.tenant.TenantContext;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class StudentService implements StudentProvisioner {

    private static final long MAX_RESUME_BYTES = 2L * 1024L * 1024L;
    private static final DateTimeFormatter DATE_SHORT =
            DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH).withZone(ZoneId.of("Asia/Kolkata"));

    private final StudentProfileRepository profileRepository;
    private final ResumeRepository resumeRepository;
    private final InstitutionSettingsRepository settingsRepository;
    private final ResumeStoragePort storagePort;
    private final AuditService auditService;
    private final ObjectMapper objectMapper;
    private final ObjectProvider<RecruiterResumeAccessPolicy> recruiterAccessPolicyProvider;

    public StudentService(
            StudentProfileRepository profileRepository,
            ResumeRepository resumeRepository,
            InstitutionSettingsRepository settingsRepository,
            ResumeStoragePort storagePort,
            AuditService auditService,
            ObjectMapper objectMapper,
            ObjectProvider<RecruiterResumeAccessPolicy> recruiterAccessPolicyProvider
    ) {
        this.profileRepository = profileRepository;
        this.resumeRepository = resumeRepository;
        this.settingsRepository = settingsRepository;
        this.storagePort = storagePort;
        this.auditService = auditService;
        this.objectMapper = objectMapper;
        this.recruiterAccessPolicyProvider = recruiterAccessPolicyProvider;
    }

    @Override
    @Transactional
    public void ensureProfileForUser(String userId, String institutionId, String name, String email, String rollNo) {
        if (profileRepository.findByInstitutionIdAndUserId(institutionId, userId).isPresent()) {
            return;
        }
        if (profileRepository.existsByInstitutionIdAndRollNoIgnoreCase(institutionId, rollNo)) {
            throw DomainException.conflict("Duplicate student identifier (" + rollNo + ") rejected.");
        }
        StudentProfile profile = new StudentProfile();
        profile.setId("stu-" + UUID.randomUUID().toString().substring(0, 8));
        profile.setInstitutionId(institutionId);
        profile.setUserId(userId);
        profile.setRollNo(rollNo);
        profile.setFullName(name);
        profile.setEmail(email);
        profileRepository.save(profile);
    }

    @Transactional(readOnly = true)
    public StudentProfileWithResumeDto getMyProfile(UserPrincipal principal) {
        String tenantId = TenantContext.getInstitutionId();
        StudentProfile profile = profileRepository.findByInstitutionIdAndUserId(tenantId, principal.getUserId())
                .orElseThrow(() -> DomainException.notFound("Student profile not found."));
        ResumeRecordDto resume = resumeRepository
                .findFirstByInstitutionIdAndStudentIdAndActiveTrueOrderByUploadedAtDesc(tenantId, profile.getId())
                .map(ResumeRecordDto::from)
                .orElse(null);
        return new StudentProfileWithResumeDto(toDto(profile), resume);
    }

    @Transactional(readOnly = true)
    public StudentProfileDto getProfileById(String studentId, UserPrincipal principal) {
        String tenantId = TenantContext.getInstitutionId();
        StudentProfile profile = profileRepository.findByInstitutionIdAndId(tenantId, studentId)
                .orElseThrow(() -> DomainException.notFound("Student profile not found."));
        if (principal.getRole() == UserRole.STUDENT && !profile.getUserId().equals(principal.getUserId())) {
            throw DomainException.forbidden("You can only view your own student profile.");
        }
        if (principal.getRole() == UserRole.RECRUITER) {
            RecruiterResumeAccessPolicy policy = recruiterAccessPolicyProvider.getIfAvailable();
            if (policy == null || !policy.canRecruiterAccessStudentResume(tenantId, principal.getCompanyId(), profile.getId())) {
                throw DomainException.forbidden("Access denied to student outside your company's applicants.");
            }
        }
        return toDto(profile);
    }

    @Transactional(readOnly = true)
    public List<StudentProfileDto> listStudents(String search, String branch, Boolean verified) {
        String tenantId = TenantContext.getInstitutionId();
        String q = search == null ? "" : search.trim().toLowerCase();
        String b = branch == null ? "" : branch.trim().toLowerCase();
        return profileRepository.findByInstitutionIdOrderByFullNameAsc(tenantId).stream()
                .filter(s -> q.isEmpty()
                        || s.getFullName().toLowerCase().contains(q)
                        || s.getRollNo().toLowerCase().contains(q)
                        || s.getEmail().toLowerCase().contains(q))
                .filter(s -> b.isEmpty() || b.equals("all") || s.getBranch().equalsIgnoreCase(b))
                .filter(s -> verified == null || s.isVerified() == verified)
                .map(this::toDto)
                .toList();
    }

    @Transactional
    public StudentProfileDto updateMyProfile(UpdateStudentProfileRequest request, UserPrincipal principal) {
        String tenantId = TenantContext.getInstitutionId();
        StudentProfile profile = profileRepository.findByInstitutionIdAndUserId(tenantId, principal.getUserId())
                .orElseThrow(() -> DomainException.notFound("Student profile not found."));

        boolean lockVerified = settingsRepository.findByInstitutionId(tenantId)
                .map(InstitutionSettings::isLockVerifiedAcademics)
                .orElse(true);

        boolean academicLocked = lockVerified && profile.isVerified();
        if (academicLocked) {
            boolean cgpaChanged = request.cgpa() != null
                    && request.cgpa().setScale(2, RoundingMode.HALF_UP).compareTo(profile.getCgpa().setScale(2, RoundingMode.HALF_UP)) != 0;
            boolean backlogsChanged = request.activeBacklogs() != null
                    && request.activeBacklogs() != profile.getActiveBacklogs();
            boolean branchChanged = request.branch() != null
                    && !request.branch().trim().equalsIgnoreCase(profile.getBranch());
            if (cgpaChanged || backlogsChanged || branchChanged) {
                throw DomainException.forbidden("Verified academic fields are locked and can only be updated by Placement Staff.");
            }
        } else {
            if (request.cgpa() != null) {
                profile.setCgpa(request.cgpa().setScale(2, RoundingMode.HALF_UP));
            }
            if (request.activeBacklogs() != null) {
                profile.setActiveBacklogs(request.activeBacklogs());
            }
            if (request.branch() != null && !request.branch().isBlank()) {
                profile.setBranch(request.branch().trim());
            }
        }

        if (request.fullName() != null && !request.fullName().isBlank()) {
            profile.setFullName(request.fullName().trim());
        }
        if (request.email() != null && !request.email().isBlank()) {
            profile.setEmail(request.email().trim().toLowerCase());
        }
        if (request.phone() != null) {
            profile.setPhone(request.phone().trim());
        }
        if (request.graduationYear() != null && !request.graduationYear().isBlank()) {
            profile.setGraduationYear(request.graduationYear().trim());
        }
        if (request.skills() != null) {
            List<String> cleaned = request.skills().stream()
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .limit(30)
                    .toList();
            profile.setSkillsJson(writeStringList(cleaned));
        }
        if (request.certifications() != null) {
            List<String> cleanedCerts = request.certifications().stream()
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .limit(30)
                    .toList();
            profile.setCertificationsJson(writeStringList(cleanedCerts));
        }
        profile.setUpdatedAt(Instant.now());
        return toDto(profileRepository.save(profile));
    }

    @Transactional
    public StudentProfileDto verifyAcademic(String studentId, VerifyAcademicRequest request, UserPrincipal actor) {
        String tenantId = TenantContext.getInstitutionId();
        StudentProfile profile = profileRepository.findByInstitutionIdAndId(tenantId, studentId)
                .orElseThrow(() -> DomainException.notFound("Student profile not found."));

        profile.setCgpa(request.cgpa().setScale(2, RoundingMode.HALF_UP));
        profile.setActiveBacklogs(request.activeBacklogs());
        profile.setBranch(request.branch().trim());
        profile.setVerified(request.verified());
        profile.setVerifiedBy(actor.actorLabel());
        profile.setUpdatedAt(Instant.now());

        StudentProfile saved = profileRepository.save(profile);
        auditService.record(
                actor.getUserId(),
                actor.actorLabel(),
                AuditAction.VERIFY_STUDENT,
                saved.getFullName() + " (" + saved.getRollNo() + ")",
                "CGPA " + saved.getCgpa() + ", Backlogs " + saved.getActiveBacklogs()
                        + ", Branch " + saved.getBranch() + ", Verified=" + saved.isVerified()
        );
        return toDto(saved);
    }

    @Transactional
    public ResumeRecordDto uploadResume(MultipartFile file, UserPrincipal principal) {
        if (file == null || file.isEmpty()) {
            throw DomainException.badRequest("Please select a PDF resume file to upload.");
        }
        if (file.getSize() > MAX_RESUME_BYTES) {
            throw DomainException.payloadTooLarge("File exceeds 2 MB limit. Please upload a smaller PDF.");
        }
        String originalName = file.getOriginalFilename() != null ? file.getOriginalFilename().trim() : "resume.pdf";
        String safeName = originalName.replaceAll("[^a-zA-Z0-9._-]", "_");
        String contentType = file.getContentType() != null ? file.getContentType().toLowerCase() : "";
        boolean hasPdfExtension = safeName.toLowerCase().endsWith(".pdf");
        boolean hasPdfMime = contentType.equals("application/pdf") || contentType.equals("application/x-pdf");
        if (!hasPdfExtension || (!contentType.isEmpty() && !hasPdfMime)) {
            throw DomainException.unsupportedMediaType("Unsupported file type. Please upload a PDF document.");
        }

        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException ex) {
            throw DomainException.badRequest("Failed to read uploaded file.");
        }
        if (!hasPdfMagicBytes(bytes)) {
            throw DomainException.unsupportedMediaType("Invalid PDF file signature. Please upload a valid PDF document.");
        }

        String tenantId = TenantContext.getInstitutionId();
        StudentProfile profile = profileRepository.findByInstitutionIdAndUserId(tenantId, principal.getUserId())
                .orElseThrow(() -> DomainException.notFound("Student profile not found."));

        List<Resume> existingActive = resumeRepository.findByInstitutionIdAndStudentIdAndActiveTrue(tenantId, profile.getId());
        existingActive.forEach(r -> r.setActive(false));
        resumeRepository.saveAll(existingActive);

        String resumeId = "res-" + UUID.randomUUID().toString().substring(0, 8);
        String storageKey = storagePort.store(tenantId, profile.getId(), resumeId, bytes);

        Resume resume = new Resume();
        resume.setId(resumeId);
        resume.setInstitutionId(tenantId);
        resume.setStudentId(profile.getId());
        resume.setFileName(safeName);
        resume.setStorageKey(storageKey);
        resume.setContentType("application/pdf");
        resume.setSizeBytes(bytes.length);
        resume.setScanStatus("ACTIVE");
        resume.setActive(true);
        resume.setUploadedAt(Instant.now());

        Resume saved = resumeRepository.save(resume);
        ResumeRecordDto dto = ResumeRecordDto.from(saved);

        auditService.record(
                principal.getUserId(),
                principal.actorLabel(),
                AuditAction.UPLOAD_RESUME,
                profile.getRollNo() + " — " + safeName,
                "Active resume updated (" + dto.sizeLabel() + ")"
        );
        return dto;
    }

    @Transactional(readOnly = true)
    public ResumeDownload downloadResume(String studentId, UserPrincipal principal) {
        String tenantId = TenantContext.getInstitutionId();
        StudentProfile profile = profileRepository.findByInstitutionIdAndId(tenantId, studentId)
                .orElseThrow(() -> DomainException.notFound("Student profile not found."));

        if (principal.getRole() == UserRole.STUDENT && !profile.getUserId().equals(principal.getUserId())) {
            throw DomainException.forbidden("You cannot download another student's resume.");
        }
        if (principal.getRole() == UserRole.RECRUITER) {
            RecruiterResumeAccessPolicy policy = recruiterAccessPolicyProvider.getIfAvailable();
            if (policy == null || !policy.canRecruiterAccessStudentResume(tenantId, principal.getCompanyId(), profile.getId())) {
                throw DomainException.forbidden("Access denied: student has not applied to your company.");
            }
        }

        Resume resume = resumeRepository
                .findFirstByInstitutionIdAndStudentIdAndActiveTrueOrderByUploadedAtDesc(tenantId, profile.getId())
                .orElseThrow(() -> DomainException.notFound("No active resume uploaded for this student."));
        byte[] content = storagePort.load(resume.getStorageKey());
        return new ResumeDownload(resume.getFileName(), resume.getContentType(), content);
    }

    public StudentProfileDto toDto(StudentProfile p) {
        return new StudentProfileDto(
                p.getId(),
                p.getRollNo(),
                p.getFullName(),
                p.getEmail(),
                p.getPhone(),
                p.getBranch(),
                p.getBranchFull(),
                p.getCgpa().doubleValue(),
                p.getActiveBacklogs(),
                p.getGraduationYear(),
                p.isVerified(),
                p.getVerifiedBy(),
                readStringList(p.getSkillsJson()),
                readStringList(p.getCertificationsJson())
        );
    }

    private boolean hasPdfMagicBytes(byte[] bytes) {
        return bytes.length >= 5
                && bytes[0] == '%'
                && bytes[1] == 'P'
                && bytes[2] == 'D'
                && bytes[3] == 'F'
                && bytes[4] == '-';
    }

    private List<String> readStringList(String json) {
        try {
            if (json == null || json.isBlank()) {
                return List.of();
            }
            return objectMapper.readValue(json, new TypeReference<List<String>>() {});
        } catch (Exception ex) {
            return List.of();
        }
    }

    private String writeStringList(List<String> items) {
        try {
            return objectMapper.writeValueAsString(items);
        } catch (Exception ex) {
            return "[]";
        }
    }

    public record StudentProfileDto(
            String id,
            String rollNo,
            String fullName,
            String email,
            String phone,
            String branch,
            String branchFull,
            double cgpa,
            int activeBacklogs,
            String graduationYear,
            boolean verified,
            String verifiedBy,
            List<String> skills,
            List<String> certifications
    ) {
    }

    public record ResumeRecordDto(
            String id,
            String fileName,
            String sizeLabel,
            String uploadedAt,
            String scanStatus
    ) {
        public static ResumeRecordDto from(Resume r) {
            long kb = Math.max(1, Math.round(r.getSizeBytes() / 1024.0));
            String sizeLabel = kb >= 1024
                    ? String.format(Locale.ENGLISH, "%.2f MB", kb / 1024.0)
                    : kb + " KB";
            return new ResumeRecordDto(
                    r.getId(),
                    r.getFileName(),
                    sizeLabel,
                    DATE_SHORT.format(r.getUploadedAt()),
                    r.getScanStatus()
            );
        }
    }

    public record StudentProfileWithResumeDto(StudentProfileDto student, ResumeRecordDto resume) {
    }

    public record ResumeDownload(String fileName, String contentType, byte[] content) {
    }

    public record UpdateStudentProfileRequest(
            @Size(min = 2, max = 150) String fullName,
            @Email String email,
            @Size(max = 30) String phone,
            @DecimalMin("0.00") @DecimalMax("10.00") BigDecimal cgpa,
            @Min(0) @Max(50) Integer activeBacklogs,
            @Size(max = 30) String branch,
            @Size(max = 10) String graduationYear,
            List<String> skills,
            List<String> certifications
    ) {
    }

    public record VerifyAcademicRequest(
            @NotNull @DecimalMin("0.00") @DecimalMax("10.00") BigDecimal cgpa,
            @NotNull @Min(0) @Max(50) Integer activeBacklogs,
            @NotBlank @Size(max = 30) String branch,
            boolean verified
    ) {
    }
}
