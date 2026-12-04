package com.studenthelp.backend.company;

import com.studenthelp.backend.audit.AuditAction;
import com.studenthelp.backend.audit.AuditService;
import com.studenthelp.backend.common.DomainException;
import com.studenthelp.backend.iam.UserRole;
import com.studenthelp.backend.security.UserPrincipal;
import com.studenthelp.backend.tenant.TenantContext;
import jakarta.validation.constraints.Email;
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
import java.util.UUID;

@Service
public class CompanyService {

    private static final DateTimeFormatter DATE_SHORT =
            DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH).withZone(ZoneId.of("Asia/Kolkata"));

    private final CompanyRepository companyRepository;
    private final AuditService auditService;

    public CompanyService(CompanyRepository companyRepository, AuditService auditService) {
        this.companyRepository = companyRepository;
        this.auditService = auditService;
    }

    @Transactional
    public CompanyDto registerCompany(RegisterCompanyRequest request) {
        String tenantId = TenantContext.getInstitutionId();
        String email = request.recruiterEmail().trim().toLowerCase();
        if (companyRepository.existsByInstitutionIdAndRecruiterEmailIgnoreCase(tenantId, email)) {
            throw DomainException.conflict("A company registration already exists for recruiter email: " + email);
        }

        Company company = new Company();
        company.setId("comp-" + UUID.randomUUID().toString().substring(0, 8));
        company.setInstitutionId(tenantId);
        company.setName(request.name().trim());
        company.setShortCode(deriveShortCode(request.shortCode(), request.name()));
        company.setIndustry(request.industry().trim());
        company.setHeadquarters(request.headquarters().trim());
        company.setPrimaryRecruiter(request.primaryRecruiter().trim());
        company.setRecruiterEmail(email);
        company.setApprovalStatus(CompanyApprovalStatus.PENDING);
        company.setApprovalNote("Awaiting administrator verification");
        company.setSubmittedAt(Instant.now());
        company.setUpdatedAt(Instant.now());
        return CompanyDto.from(companyRepository.save(company));
    }

    @Transactional(readOnly = true)
    public List<CompanyDto> listCompanies(UserPrincipal principal) {
        String tenantId = TenantContext.getInstitutionId();
        if (principal.getRole() == UserRole.RECRUITER) {
            if (principal.getCompanyId() == null) {
                return List.of();
            }
            return companyRepository.findByInstitutionIdAndId(tenantId, principal.getCompanyId())
                    .map(CompanyDto::from)
                    .map(List::of)
                    .orElse(List.of());
        }
        return companyRepository.findByInstitutionIdOrderBySubmittedAtDesc(tenantId).stream()
                .map(CompanyDto::from)
                .toList();
    }

    @Transactional
    public CompanyDto updateCompany(String companyId, UpdateCompanyRequest request, UserPrincipal principal) {
        if (principal.getRole() == UserRole.RECRUITER && !companyId.equals(principal.getCompanyId())) {
            throw DomainException.forbidden("Access denied: Recruiters can only edit their assigned company profile.");
        }
        String tenantId = TenantContext.getInstitutionId();
        Company company = companyRepository.findByInstitutionIdAndId(tenantId, companyId)
                .orElseThrow(() -> DomainException.notFound("Company not found."));

        if (request.name() != null && !request.name().isBlank()) {
            company.setName(request.name().trim());
        }
        if (request.industry() != null && !request.industry().isBlank()) {
            company.setIndustry(request.industry().trim());
        }
        if (request.headquarters() != null && !request.headquarters().isBlank()) {
            company.setHeadquarters(request.headquarters().trim());
        }
        if (request.primaryRecruiter() != null && !request.primaryRecruiter().isBlank()) {
            company.setPrimaryRecruiter(request.primaryRecruiter().trim());
        }
        if (request.recruiterEmail() != null && !request.recruiterEmail().isBlank()) {
            company.setRecruiterEmail(request.recruiterEmail().trim().toLowerCase());
        }
        company.setUpdatedAt(Instant.now());
        return CompanyDto.from(companyRepository.save(company));
    }

    @Transactional
    public CompanyDto decideApproval(String companyId, DecideApprovalRequest request, UserPrincipal actor) {
        if (request.approvalStatus() == CompanyApprovalStatus.PENDING) {
            throw DomainException.badRequest("Approval decision must be Approved or Rejected.");
        }
        String tenantId = TenantContext.getInstitutionId();
        Company company = companyRepository.findByInstitutionIdAndId(tenantId, companyId)
                .orElseThrow(() -> DomainException.notFound("Company not found."));

        company.setApprovalStatus(request.approvalStatus());
        company.setDecidedBy(actor.actorLabel());
        String note = request.note() != null && !request.note().isBlank()
                ? request.note().trim()
                : request.approvalStatus().getWireValue() + " on " + DATE_SHORT.format(Instant.now()) + " by " + actor.actorLabel();
        company.setApprovalNote(note);
        company.setUpdatedAt(Instant.now());

        Company saved = companyRepository.save(company);
        AuditAction action = request.approvalStatus() == CompanyApprovalStatus.APPROVED
                ? AuditAction.APPROVE_COMPANY
                : AuditAction.REJECT_COMPANY;
        auditService.record(
                actor.getUserId(),
                actor.actorLabel(),
                action,
                saved.getName(),
                "Approval status updated to " + request.approvalStatus().getWireValue()
        );
        return CompanyDto.from(saved);
    }

    private String deriveShortCode(String requestedCode, String companyName) {
        if (requestedCode != null && !requestedCode.isBlank()) {
            return requestedCode.trim().toUpperCase(Locale.ENGLISH);
        }
        String letters = companyName.replaceAll("[^a-zA-Z]", "").toUpperCase(Locale.ENGLISH);
        return letters.length() >= 2 ? letters.substring(0, 2) : "CO";
    }

    public record RegisterCompanyRequest(
            @NotBlank @Size(min = 2, max = 180) String name,
            @Size(max = 10) String shortCode,
            @NotBlank @Size(max = 180) String industry,
            @NotBlank @Size(max = 180) String headquarters,
            @NotBlank @Size(max = 150) String primaryRecruiter,
            @NotBlank @Email String recruiterEmail
    ) {
    }

    public record UpdateCompanyRequest(
            @Size(min = 2, max = 180) String name,
            @Size(max = 180) String industry,
            @Size(max = 180) String headquarters,
            @Size(max = 150) String primaryRecruiter,
            @Email String recruiterEmail
    ) {
    }

    public record DecideApprovalRequest(
            @NotNull CompanyApprovalStatus approvalStatus,
            @Size(max = 255) String note
    ) {
    }

    public record CompanyDto(
            String id,
            String name,
            String shortCode,
            String industry,
            String headquarters,
            String primaryRecruiter,
            String recruiterEmail,
            CompanyApprovalStatus approvalStatus,
            String approvalNote,
            String submittedAt
    ) {
        public static CompanyDto from(Company c) {
            return new CompanyDto(
                    c.getId(),
                    c.getName(),
                    c.getShortCode(),
                    c.getIndustry(),
                    c.getHeadquarters(),
                    c.getPrimaryRecruiter(),
                    c.getRecruiterEmail(),
                    c.getApprovalStatus(),
                    c.getApprovalNote(),
                    DATE_SHORT.format(c.getSubmittedAt())
            );
        }
    }
}
