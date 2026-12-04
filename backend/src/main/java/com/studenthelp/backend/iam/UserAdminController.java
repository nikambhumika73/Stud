package com.studenthelp.backend.iam;

import com.studenthelp.backend.common.ApiResponse;
import com.studenthelp.backend.security.UserPrincipal;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/users")
public class UserAdminController {

    private final UserAdminService userAdminService;

    public UserAdminController(UserAdminService userAdminService) {
        this.userAdminService = userAdminService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'OFFICER')")
    public ApiResponse<List<UserAdminService.ManagedUserDto>> listUsers() {
        return ApiResponse.ok(userAdminService.listUsers());
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'OFFICER')")
    public ResponseEntity<ApiResponse<UserAdminService.ManagedUserDto>> createUser(
            @Valid @RequestBody UserAdminService.CreateUserRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        UserAdminService.ManagedUserDto created = userAdminService.createUser(request, principal);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(created, "Added " + created.name()));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN', 'OFFICER')")
    public ApiResponse<UserAdminService.ManagedUserDto> updateUserStatus(
            @PathVariable String id,
            @RequestBody(required = false) UserAdminService.UpdateStatusRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ApiResponse.ok(userAdminService.updateUserStatus(id, request, principal), "User account state updated");
    }

    @PatchMapping("/{id}/role")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<UserAdminService.ManagedUserDto> updateUserRole(
            @PathVariable String id,
            @Valid @RequestBody UserAdminService.UpdateRoleRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ApiResponse.ok(userAdminService.updateUserRole(id, request, principal), "User role updated and logged");
    }
}
