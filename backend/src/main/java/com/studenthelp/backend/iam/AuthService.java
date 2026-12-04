package com.studenthelp.backend.iam;

import com.studenthelp.backend.audit.AuditAction;
import com.studenthelp.backend.audit.AuditService;
import com.studenthelp.backend.common.DomainException;
import com.studenthelp.backend.config.AppProperties;
import com.studenthelp.backend.security.JwtService;
import com.studenthelp.backend.security.TokenBlocklistStore;
import com.studenthelp.backend.security.UserPrincipal;
import com.studenthelp.backend.tenant.InstitutionSettings;
import com.studenthelp.backend.tenant.InstitutionSettingsRepository;
import com.studenthelp.backend.tenant.TenantContext;
import com.studenthelp.backend.tenant.TenantService;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;

@Service
public class AuthService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final AppUserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final InstitutionSettingsRepository settingsRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final TokenBlocklistStore blocklistStore;
    private final AuditService auditService;
    private final TenantService tenantService;
    private final AppProperties properties;

    public AuthService(
            AppUserRepository userRepository,
            RefreshTokenRepository refreshTokenRepository,
            PasswordResetTokenRepository passwordResetTokenRepository,
            InstitutionSettingsRepository settingsRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            TokenBlocklistStore blocklistStore,
            AuditService auditService,
            TenantService tenantService,
            AppProperties properties
    ) {
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordResetTokenRepository = passwordResetTokenRepository;
        this.settingsRepository = settingsRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.blocklistStore = blocklistStore;
        this.auditService = auditService;
        this.tenantService = tenantService;
        this.properties = properties;
    }

    @Transactional(noRollbackFor = DomainException.class)
    public AuthSessionResponse login(LoginRequest request) {
        String tenantId = TenantContext.getInstitutionId();
        String normalizedEmail = request.email().trim().toLowerCase();

        AppUser user = userRepository.findByInstitutionIdAndEmailIgnoreCase(tenantId, normalizedEmail)
                .orElse(null);

        if (user == null || !user.isActive() || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            auditService.recordWithResult(
                    tenantId,
                    user != null ? user.getId() : null,
                    normalizedEmail,
                    AuditAction.LOGIN_FAILED,
                    "Auth Session",
                    "Failed sign-in attempt for " + normalizedEmail,
                    "FAILURE"
            );
            throw DomainException.unauthorized(
                    "Unable to sign in. Please verify your institutional credentials or contact an administrator."
            );
        }

        if (request.role() != null && request.role() != user.getRole()) {
            auditService.recordWithResult(
                    tenantId,
                    user.getId(),
                    normalizedEmail,
                    AuditAction.LOGIN_FAILED,
                    "Auth Session",
                    "Role mismatch on sign-in for " + normalizedEmail,
                    "FAILURE"
            );
            throw DomainException.unauthorized(
                    "Unable to sign in. Please verify your institutional credentials or contact an administrator."
            );
        }

        long accessTtl = resolveAccessTtlSeconds(tenantId);
        JwtService.IssuedToken access = jwtService.issueAccessToken(
                user.getId(),
                user.getInstitutionId(),
                user.getName(),
                user.getEmail(),
                user.getRole(),
                user.getCompanyId(),
                user.getRollNo(),
                accessTtl
        );
        String rawRefresh = createRefreshToken(user, UUID.randomUUID().toString());

        auditService.recordWithResult(
                tenantId,
                user.getId(),
                formatActor(user),
                AuditAction.LOGIN_SUCCEEDED,
                user.getEmail(),
                "Signed in as " + user.getRole().getWireValue(),
                "SUCCESS"
        );

        return new AuthSessionResponse(
                access.token(),
                rawRefresh,
                accessTtl,
                UserSummary.from(user)
        );
    }

    @Transactional(noRollbackFor = DomainException.class)
    public AuthSessionResponse refresh(RefreshRequest request) {
        String hash = sha256Hex(request.refreshToken());
        RefreshToken existing = refreshTokenRepository.findByTokenHash(hash)
                .orElseThrow(() -> DomainException.unauthorized("Invalid or expired refresh token."));

        if (existing.getRevokedAt() != null) {
            // Token reuse detection: revoke entire token family
            List<RefreshToken> familyTokens = refreshTokenRepository.findByFamilyIdAndRevokedAtIsNull(existing.getFamilyId());
            Instant now = Instant.now();
            familyTokens.forEach(t -> t.setRevokedAt(now));
            refreshTokenRepository.saveAll(familyTokens);
            throw DomainException.unauthorized("Refresh token was already used or revoked.");
        }

        if (existing.getExpiresAt().isBefore(Instant.now())) {
            throw DomainException.unauthorized("Refresh token expired. Please sign in again.");
        }

        AppUser user = userRepository.findByInstitutionIdAndId(existing.getInstitutionId(), existing.getUserId())
                .orElseThrow(() -> DomainException.unauthorized("Account not found."));
        if (!user.isActive()) {
            throw DomainException.unauthorized("Account is deactivated.");
        }

        existing.setRevokedAt(Instant.now());
        refreshTokenRepository.save(existing);

        long accessTtl = resolveAccessTtlSeconds(user.getInstitutionId());
        JwtService.IssuedToken access = jwtService.issueAccessToken(
                user.getId(),
                user.getInstitutionId(),
                user.getName(),
                user.getEmail(),
                user.getRole(),
                user.getCompanyId(),
                user.getRollNo(),
                accessTtl
        );
        String nextRefresh = createRefreshToken(user, existing.getFamilyId());

        return new AuthSessionResponse(access.token(), nextRefresh, accessTtl, UserSummary.from(user));
    }

    @Transactional
    public ReauthResponse reauthenticate(ReauthRequest request, UserPrincipal principal) {
        AppUser user = userRepository.findByInstitutionIdAndId(principal.getInstitutionId(), principal.getUserId())
                .orElseThrow(() -> DomainException.unauthorized("User not found."));
        if (!user.isActive() || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw DomainException.unauthorized("Invalid password.");
        }
        long accessTtl = resolveAccessTtlSeconds(user.getInstitutionId());
        JwtService.IssuedToken access = jwtService.issueAccessToken(
                user.getId(),
                user.getInstitutionId(),
                user.getName(),
                user.getEmail(),
                user.getRole(),
                user.getCompanyId(),
                user.getRollNo(),
                accessTtl
        );
        return new ReauthResponse(access.token(), accessTtl);
    }

    @Transactional
    public void logout(UserPrincipal principal) {
        if (principal == null) {
            return;
        }
        long exp = Instant.now().getEpochSecond() + resolveAccessTtlSeconds(principal.getInstitutionId());
        blocklistStore.revokeToken(principal.getTokenId(), exp);
        List<RefreshToken> activeTokens = refreshTokenRepository
                .findByInstitutionIdAndUserIdAndRevokedAtIsNull(principal.getInstitutionId(), principal.getUserId());
        Instant now = Instant.now();
        activeTokens.forEach(t -> t.setRevokedAt(now));
        refreshTokenRepository.saveAll(activeTokens);
    }

    @Transactional
    public PasswordResetRequestResponse requestPasswordReset(PasswordResetRequest request) {
        String tenantId = TenantContext.getInstitutionId();
        String email = request.email().trim().toLowerCase();
        userRepository.findByInstitutionIdAndEmailIgnoreCase(tenantId, email).ifPresent(user -> {
            if (user.isActive()) {
                String rawToken = randomToken();
                PasswordResetToken reset = new PasswordResetToken();
                reset.setId("rst-" + UUID.randomUUID().toString().substring(0, 8));
                reset.setInstitutionId(tenantId);
                reset.setUserId(user.getId());
                reset.setTokenHash(sha256Hex(rawToken));
                reset.setExpiresAt(Instant.now().plusSeconds(900));
                passwordResetTokenRepository.save(reset);
            }
        });
        return new PasswordResetRequestResponse(
                "If an active institutional account exists for this email, reset instructions have been issued."
        );
    }

    @Transactional
    public void confirmPasswordReset(PasswordResetConfirmRequest request) {
        String hash = sha256Hex(request.token());
        PasswordResetToken reset = passwordResetTokenRepository.findByTokenHash(hash)
                .orElseThrow(() -> DomainException.badRequest("Invalid or expired password reset token."));
        if (reset.getUsedAt() != null || reset.getExpiresAt().isBefore(Instant.now())) {
            throw DomainException.badRequest("Invalid or expired password reset token.");
        }
        AppUser user = userRepository.findByInstitutionIdAndId(reset.getInstitutionId(), reset.getUserId())
                .orElseThrow(() -> DomainException.notFound("User account not found."));
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        user.setUpdatedAt(Instant.now());
        userRepository.save(user);

        reset.setUsedAt(Instant.now());
        passwordResetTokenRepository.save(reset);

        blocklistStore.revokeAllForUserBefore(user.getId(), Instant.now().getEpochSecond());
        auditService.recordWithResult(
                user.getInstitutionId(),
                user.getId(),
                formatActor(user),
                AuditAction.PASSWORD_RESET,
                user.getEmail(),
                "Password reset completed",
                "SUCCESS"
        );
    }

    @Transactional(readOnly = true)
    public MeResponse me(UserPrincipal principal) {
        AppUser user = userRepository.findByInstitutionIdAndId(principal.getInstitutionId(), principal.getUserId())
                .orElseThrow(() -> DomainException.unauthorized("User account not found."));
        if (!user.isActive()) {
            throw DomainException.unauthorized("Account is deactivated.");
        }
        return new MeResponse(UserSummary.from(user), tenantService.getSettings());
    }

    private long resolveAccessTtlSeconds(String tenantId) {
        return settingsRepository.findByInstitutionId(tenantId)
                .map(InstitutionSettings::getSessionTimeoutMinutes)
                .map(mins -> Math.max(60L, mins * 60L))
                .orElse(properties.getJwt().getAccessExpirationSeconds());
    }

    private String createRefreshToken(AppUser user, String familyId) {
        String raw = randomToken();
        RefreshToken rt = new RefreshToken();
        rt.setId("rt-" + UUID.randomUUID().toString().substring(0, 8));
        rt.setInstitutionId(user.getInstitutionId());
        rt.setUserId(user.getId());
        rt.setFamilyId(familyId);
        rt.setTokenHash(sha256Hex(raw));
        rt.setExpiresAt(Instant.now().plusSeconds(properties.getJwt().getRefreshExpirationSeconds()));
        refreshTokenRepository.save(rt);
        return raw;
    }

    private String formatActor(AppUser user) {
        if (user.getRole() == UserRole.ADMIN) {
            return user.getName();
        }
        String label = switch (user.getRole()) {
            case STUDENT -> "Student";
            case OFFICER -> "Officer";
            case RECRUITER -> "Recruiter";
            case ADMIN -> "Admin";
        };
        return user.getName() + " (" + label + ")";
    }

    public static String sha256Hex(String raw) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(raw.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (Exception ex) {
            throw new IllegalStateException("SHA-256 unavailable", ex);
        }
    }

    private static String randomToken() {
        byte[] bytes = new byte[32];
        SECURE_RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    public record LoginRequest(
            @NotBlank @Email String email,
            @NotBlank String password,
            UserRole role
    ) {
    }

    public record RefreshRequest(@NotBlank String refreshToken) {
    }

    public record ReauthRequest(@NotBlank String password) {
    }

    public record PasswordResetRequest(@NotBlank @Email String email) {
    }

    public record PasswordResetConfirmRequest(
            @NotBlank String token,
            @NotBlank @Size(min = 8, max = 128) String newPassword
    ) {
    }

    public record UserSummary(
            String id,
            String name,
            String email,
            UserRole role,
            boolean active,
            String companyId,
            String rollNo,
            String institutionId
    ) {
        public static UserSummary from(AppUser u) {
            return new UserSummary(
                    u.getId(),
                    u.getName(),
                    u.getEmail(),
                    u.getRole(),
                    u.isActive(),
                    u.getCompanyId(),
                    u.getRollNo(),
                    u.getInstitutionId()
            );
        }
    }

    public record AuthSessionResponse(
            String accessToken,
            String refreshToken,
            long expiresInSeconds,
            UserSummary user
    ) {
    }

    public record ReauthResponse(String accessToken, long expiresInSeconds) {
    }

    public record PasswordResetRequestResponse(String message) {
    }

    public record MeResponse(UserSummary user, TenantService.InstitutionSettingsDto institutionSettings) {
    }
}
