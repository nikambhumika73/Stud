package com.studenthelp.backend.notification;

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
@RequestMapping("/api/v1")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping("/notifications")
    public ApiResponse<List<NotificationService.NotificationDto>> listMyNotifications(
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ApiResponse.ok(notificationService.listMyNotifications(principal));
    }

    @PatchMapping("/notifications/{id}/read")
    public ApiResponse<Void> markRead(
            @PathVariable String id,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        notificationService.markRead(id, principal);
        return ApiResponse.ok(null, "Notification marked as read");
    }

    @PatchMapping("/notifications/read-all")
    public ApiResponse<Void> markAllRead(@AuthenticationPrincipal UserPrincipal principal) {
        notificationService.markAllRead(principal);
        return ApiResponse.ok(null, "All notifications marked as read");
    }

    @GetMapping("/announcements")
    public ApiResponse<List<NotificationService.AnnouncementDto>> listAnnouncements() {
        return ApiResponse.ok(notificationService.listAnnouncements());
    }

    @PostMapping("/announcements")
    @PreAuthorize("hasAnyRole('OFFICER', 'ADMIN')")
    public ResponseEntity<ApiResponse<NotificationService.AnnouncementDto>> publishAnnouncement(
            @Valid @RequestBody NotificationService.CreateAnnouncementRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(notificationService.publishAnnouncement(request), "Placement announcement published"));
    }
}
