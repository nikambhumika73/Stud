package com.studenthelp.backend.tenant;

import com.studenthelp.backend.audit.AuditAction;
import com.studenthelp.backend.audit.AuditService;
import com.studenthelp.backend.common.DomainException;
import com.studenthelp.backend.security.UserPrincipal;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class TenantService {

    private final InstitutionRepository institutionRepository;
    private final InstitutionSettingsRepository settingsRepository;
    private final PlacementCycleRepository cycleRepository;
    private final AuditService auditService;

    public TenantService(
            InstitutionRepository institutionRepository,
            InstitutionSettingsRepository settingsRepository,
            PlacementCycleRepository cycleRepository,
            AuditService auditService
    ) {
        this.institutionRepository = institutionRepository;
        this.settingsRepository = settingsRepository;
        this.cycleRepository = cycleRepository;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public InstitutionSettingsDto getSettings() {
        String tenantId = TenantContext.getInstitutionId();
        InstitutionSettings settings = settingsRepository.findByInstitutionId(tenantId)
                .orElseThrow(() -> DomainException.notFound("Institution settings not found for tenant: " + tenantId));
        return InstitutionSettingsDto.from(settings);
    }

    @Transactional
    public InstitutionSettingsDto updateSettings(UpdateInstitutionSettingsRequest request, UserPrincipal actor) {
        String tenantId = TenantContext.getInstitutionId();
        InstitutionSettings settings = settingsRepository.findByInstitutionId(tenantId)
                .orElseThrow(() -> DomainException.notFound("Institution settings not found for tenant: " + tenantId));

        if (request.lockVerifiedAcademics() != null) {
            settings.setLockVerifiedAcademics(request.lockVerifiedAcademics());
        }
        if (request.allowApplicationWithdrawal() != null) {
            settings.setAllowApplicationWithdrawal(request.allowApplicationWithdrawal());
        }
        if (request.sessionTimeoutMinutes() != null) {
            settings.setSessionTimeoutMinutes(request.sessionTimeoutMinutes());
        }
        if (request.placementDenominatorRule() != null && !request.placementDenominatorRule().isBlank()) {
            settings.setPlacementDenominatorRule(request.placementDenominatorRule().trim());
        }
        settings.setUpdatedAt(Instant.now());
        settingsRepository.save(settings);

        auditService.record(
                actor.getUserId(),
                actor.actorLabel(),
                AuditAction.POLICY_UPDATE,
                settings.getInstitutionName() + " (" + settings.getInstitutionId() + ")",
                "Lock Academics=" + settings.isLockVerifiedAcademics()
                        + ", Withdrawal=" + settings.isAllowApplicationWithdrawal()
                        + ", Idle Timeout=" + settings.getSessionTimeoutMinutes() + "m"
        );
        return InstitutionSettingsDto.from(settings);
    }

    @Transactional(readOnly = true)
    public List<PlacementCycleDto> listCycles() {
        String tenantId = TenantContext.getInstitutionId();
        return cycleRepository.findByInstitutionIdOrderByCycleNameDesc(tenantId).stream()
                .map(PlacementCycleDto::from)
                .toList();
    }

    @Transactional
    public PlacementCycleDto createCycle(CreateCycleRequest request) {
        String tenantId = TenantContext.getInstitutionId();
        String name = request.cycleName().trim();
        if (cycleRepository.findByInstitutionIdAndCycleName(tenantId, name).isPresent()) {
            throw DomainException.conflict("Placement cycle already exists: " + name);
        }
        PlacementCycle cycle = new PlacementCycle();
        cycle.setId("cyc-" + UUID.randomUUID().toString().substring(0, 8));
        cycle.setInstitutionId(tenantId);
        cycle.setCycleName(name);
        cycle.setEligibleStudents(request.eligibleStudents() != null ? request.eligibleStudents() : 0);
        cycle.setStatus(request.status() != null && !request.status().isBlank() ? request.status().trim() : "ACTIVE");
        return PlacementCycleDto.from(cycleRepository.save(cycle));
    }

    @Transactional
    public InstitutionSettings ensureDefaultTenant(String tenantId, String name, String slug) {
        if (institutionRepository.findById(tenantId).isEmpty()) {
            Institution inst = new Institution();
            inst.setId(tenantId);
            inst.setName(name);
            inst.setSlug(slug);
            inst.setPlanTier("Standard Campus");
            institutionRepository.save(inst);
        }
        return settingsRepository.findByInstitutionId(tenantId).orElseGet(() -> {
            InstitutionSettings s = new InstitutionSettings();
            s.setInstitutionId(tenantId);
            s.setInstitutionName(name);
            return settingsRepository.save(s);
        });
    }

    public record InstitutionSettingsDto(
            String institutionId,
            String institutionName,
            String planTier,
            boolean lockVerifiedAcademics,
            boolean allowApplicationWithdrawal,
            int sessionTimeoutMinutes,
            String placementDenominatorRule
    ) {
        public static InstitutionSettingsDto from(InstitutionSettings s) {
            return new InstitutionSettingsDto(
                    s.getInstitutionId(),
                    s.getInstitutionName(),
                    s.getPlanTier(),
                    s.isLockVerifiedAcademics(),
                    s.isAllowApplicationWithdrawal(),
                    s.getSessionTimeoutMinutes(),
                    s.getPlacementDenominatorRule()
            );
        }
    }

    public record UpdateInstitutionSettingsRequest(
            Boolean lockVerifiedAcademics,
            Boolean allowApplicationWithdrawal,
            @Min(1) @Max(1440) Integer sessionTimeoutMinutes,
            String placementDenominatorRule
    ) {
    }

    public record PlacementCycleDto(
            String id,
            String cycleName,
            int eligibleStudents,
            String status
    ) {
        public static PlacementCycleDto from(PlacementCycle c) {
            return new PlacementCycleDto(c.getId(), c.getCycleName(), c.getEligibleStudents(), c.getStatus());
        }
    }

    public record CreateCycleRequest(
            @NotBlank String cycleName,
            @Min(0) Integer eligibleStudents,
            String status
    ) {
    }
}
