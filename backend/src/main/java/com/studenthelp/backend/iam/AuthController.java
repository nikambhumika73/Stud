package com.studenthelp.backend.iam;

import com.studenthelp.backend.common.ApiResponse;
import com.studenthelp.backend.security.UserPrincipal;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public ApiResponse<AuthService.AuthSessionResponse> login(@Valid @RequestBody AuthService.LoginRequest request) {
        return ApiResponse.ok(authService.login(request));
    }

    @PostMapping("/refresh")
    public ApiResponse<AuthService.AuthSessionResponse> refresh(@Valid @RequestBody AuthService.RefreshRequest request) {
        return ApiResponse.ok(authService.refresh(request));
    }

    @PostMapping("/reauth")
    public ApiResponse<AuthService.ReauthResponse> reauthenticate(
            @Valid @RequestBody AuthService.ReauthRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ApiResponse.ok(authService.reauthenticate(request, principal), "Session re-authenticated");
    }

    @PostMapping("/logout")
    public ApiResponse<Void> logout(@AuthenticationPrincipal UserPrincipal principal) {
        authService.logout(principal);
        return ApiResponse.ok(null, "Signed out");
    }

    @PostMapping("/password-reset/request")
    public ApiResponse<AuthService.PasswordResetRequestResponse> requestPasswordReset(
            @Valid @RequestBody AuthService.PasswordResetRequest request
    ) {
        return ApiResponse.ok(authService.requestPasswordReset(request));
    }

    @PostMapping("/password-reset/confirm")
    public ApiResponse<Void> confirmPasswordReset(
            @Valid @RequestBody AuthService.PasswordResetConfirmRequest request
    ) {
        authService.confirmPasswordReset(request);
        return ApiResponse.ok(null, "Password updated successfully");
    }

    @GetMapping("/me")
    public ApiResponse<AuthService.MeResponse> me(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.ok(authService.me(principal));
    }
}
