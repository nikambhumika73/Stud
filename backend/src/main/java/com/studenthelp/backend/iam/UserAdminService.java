package com.studenthelp.backend.iam;

import com.studenthelp.backend.audit.AuditAction;
import com.studenthelp.backend.audit.AuditService;
import com.studenthelp.backend.common.DomainException;
import com.studenthelp.backend.security.TokenBlocklistStore;
import com.studenthelp.backend.security.UserPrincipal;
import com.studenthelp.backend.tenant.TenantContext;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class UserAdminService {

    private final AppUserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final TokenBlocklistStore blocklistStore;
    private final AuditService auditService;
    private final ObjectProvider<StudentProvisioner> studentProvisionerProvider;

    public UserAdminService(
            AppUserRepository userRepository,
            RefreshTokenRepository refreshTokenRepository,
            PasswordEncoder passwordEncoder,
            TokenBlocklistStore blocklistStore,
            AuditService auditService,
            ObjectProvider<StudentProvisioner> studentProvisionerProvider
    ) {
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.blocklistStore = blocklistStore;
        this.auditService = auditService;
        this.studentProvisionerProvider = studentProvisionerProvider;
    }

    @Transactional(readOnly = true)
    public List<ManagedUserDto> listUsers() {
        String tenantId = TenantContext.getInstitutionId();
        return userRepository.findByInstitutionIdOrderByCreatedAtDesc(tenantId).stream()
                .map(ManagedUserDto::from)
                .toList();
    }

    @Transactional
    public ManagedUserDto createUser(CreateUserRequest request, UserPrincipal actor) {
        String tenantId = TenantContext.getInstitutionId();
        String emailNorm = request.email().trim().toLowerCase();
        if (userRepository.existsByInstitutionIdAndEmailIgnoreCase(tenantId, emailNorm)) {
            throw DomainException.conflict("A user with this institutional email already exists.");
        }

        String rollNo = request.rollNo() != null && !request.rollNo().isBlank()
                ? request.rollNo().trim()
                : null;
        if (rollNo != null && userRepository.existsByInstitutionIdAndRollNoIgnoreCase(tenantId, rollNo)) {
            throw DomainException.conflict("Duplicate student identifier (" + rollNo + ") rejected.");
        }

        String rawPassword = (request.password() != null && !request.password().isBlank())
                ? request.password()
                : UUID.randomUUID().toString();

        AppUser user = new AppUser();
        user.setId("usr-" + UUID.randomUUID().toString().substring(0, 8));
        user.setInstitutionId(tenantId);
        user.setName(request.name().trim());
        user.setEmail(emailNorm);
        user.setPasswordHash(passwordEncoder.encode(rawPassword));
        user.setRole(request.role());
        user.setActive(true);
        user.setRollNo(rollNo);
        user.setCompanyId(request.companyId() != null && !request.companyId().isBlank()
                ? request.companyId().trim()
                : null);

        AppUser saved = userRepository.save(user);

        if (saved.getRole() == UserRole.STUDENT) {
            StudentProvisioner provisioner = studentProvisionerProvider.getIfAvailable();
            if (provisioner != null) {
                provisioner.ensureProfileForUser(
                        saved.getId(),
                        tenantId,
                        saved.getName(),
                        saved.getEmail(),
                        rollNo != null ? rollNo : "STU-" + saved.getId().substring(4)
                );
            }
        }

        auditService.record(
                actor.getUserId(),
                actor.actorLabel(),
                AuditAction.USER_ADMIN,
                saved.getName() + " (" + saved.getEmail() + ")",
                "Created user with role " + saved.getRole().getWireValue()
        );
        return ManagedUserDto.from(saved);
    }

    @Transactional
    public ManagedUserDto updateUserStatus(String userId, UpdateStatusRequest request, UserPrincipal actor) {
        String tenantId = TenantContext.getInstitutionId();
        AppUser target = userRepository.findByInstitutionIdAndId(tenantId, userId)
                .orElseThrow(() -> DomainException.notFound("User account not found."));
        boolean nextActive = request != null && request.active() != null ? request.active() : !target.isActive();
        target.setActive(nextActive);
        target.setUpdatedAt(Instant.now());
        userRepository.save(target);

        if (!nextActive) {
            blocklistStore.revokeAllForUserBefore(target.getId(), Instant.now().getEpochSecond());
            List<RefreshToken> activeTokens =
                    refreshTokenRepository.findByInstitutionIdAndUserIdAndRevokedAtIsNull(tenantId, target.getId());
            Instant now = Instant.now();
            activeTokens.forEach(t -> t.setRevokedAt(now));
            refreshTokenRepository.saveAll(activeTokens);
        }

        auditService.record(
                actor.getUserId(),
                actor.actorLabel(),
                AuditAction.USER_ADMIN,
                target.getName() + " (" + target.getEmail() + ")",
                "Account " + (nextActive ? "activated" : "deactivated")
        );
        return ManagedUserDto.from(target);
    }

    @Transactional
    public ManagedUserDto updateUserRole(String userId, UpdateRoleRequest request, UserPrincipal actor) {
        String tenantId = TenantContext.getInstitutionId();
        AppUser target = userRepository.findByInstitutionIdAndId(tenantId, userId)
                .orElseThrow(() -> DomainException.notFound("User account not found."));
        UserRole previousRole = target.getRole();
        target.setRole(request.role());
        target.setUpdatedAt(Instant.now());
        userRepository.save(target);

        blocklistStore.revokeAllForUserBefore(target.getId(), Instant.now().getEpochSecond());

        auditService.record(
                actor.getUserId(),
                actor.actorLabel(),
                AuditAction.USER_ADMIN,
                target.getName() + " (" + target.getEmail() + ")",
                "Role changed from " + previousRole.getWireValue() + " to " + request.role().getWireValue()
        );
        return ManagedUserDto.from(target);
    }

    public record CreateUserRequest(
            @NotBlank @Size(min = 2, max = 150) String name,
            @NotBlank @Email String email,
            @Size(min = 8, max = 128) String password,
            @NotNull UserRole role,
            String rollNo,
            String companyId
    ) {
    }

    public record UpdateStatusRequest(Boolean active) {
    }

    public record UpdateRoleRequest(@NotNull UserRole role) {
    }

    public record ManagedUserDto(
            String id,
            String name,
            String email,
            UserRole role,
            boolean active,
            String companyId,
            String rollNo
    ) {
        public static ManagedUserDto from(AppUser u) {
            return new ManagedUserDto(
                    u.getId(),
                    u.getName(),
                    u.getEmail(),
                    u.getRole(),
                    u.isActive(),
                    u.getCompanyId(),
                    u.getRollNo()
            );
        }
    }
}
