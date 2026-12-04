package com.studenthelp.backend.notification;

import com.studenthelp.backend.common.DomainException;
import com.studenthelp.backend.iam.AppUser;
import com.studenthelp.backend.iam.AppUserRepository;
import com.studenthelp.backend.security.UserPrincipal;
import com.studenthelp.backend.tenant.TenantContext;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Service
public class NotificationService {

    private static final DateTimeFormatter DATE_SHORT =
            DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH).withZone(ZoneId.of("Asia/Kolkata"));

    private final NotificationRepository notificationRepository;
    private final AnnouncementRepository announcementRepository;
    private final OutboxEventRepository outboxEventRepository;
    private final AppUserRepository userRepository;
    private final ObjectMapper objectMapper;

    public NotificationService(
            NotificationRepository notificationRepository,
            AnnouncementRepository announcementRepository,
            OutboxEventRepository outboxEventRepository,
            AppUserRepository userRepository,
            ObjectMapper objectMapper
    ) {
        this.notificationRepository = notificationRepository;
        this.announcementRepository = announcementRepository;
        this.outboxEventRepository = outboxEventRepository;
        this.userRepository = userRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public void notifyUser(String userId, String title, String message, String targetScreen) {
        String tenantId = TenantContext.getInstitutionId();
        PlacementNotification n = new PlacementNotification();
        n.setId("not-" + UUID.randomUUID().toString().substring(0, 8));
        n.setInstitutionId(tenantId);
        n.setUserId(userId);
        n.setTitle(title);
        n.setMessage(message);
        n.setTargetScreen(targetScreen);
        n.setUnread(true);
        n.setCreatedAt(Instant.now());
        notificationRepository.save(n);
        recordOutbox(tenantId, "IN_APP_NOTIFICATION", Map.of("userId", userId, "title", title));
    }

    @Transactional
    public void notifyAllActiveStudents(String title, String message, String targetScreen) {
        String tenantId = TenantContext.getInstitutionId();
        List<AppUser> users = userRepository.findByInstitutionIdOrderByCreatedAtDesc(tenantId);
        for (AppUser user : users) {
            if (user.isActive() && user.getRole() == com.studenthelp.backend.iam.UserRole.STUDENT) {
                PlacementNotification n = new PlacementNotification();
                n.setId("not-" + UUID.randomUUID().toString().substring(0, 8));
                n.setInstitutionId(tenantId);
                n.setUserId(user.getId());
                n.setTitle(title);
                n.setMessage(message);
                n.setTargetScreen(targetScreen);
                n.setUnread(true);
                n.setCreatedAt(Instant.now());
                notificationRepository.save(n);
            }
        }
        recordOutbox(tenantId, "JOB_PUBLISHED_FANOUT", Map.of("title", title));
    }

    @Transactional
    public void recordOutbox(String institutionId, String eventType, Object payload) {
        OutboxEvent event = new OutboxEvent();
        event.setId("out-" + UUID.randomUUID().toString().substring(0, 8));
        event.setInstitutionId(institutionId);
        event.setEventType(eventType);
        try {
            event.setPayloadJson(objectMapper.writeValueAsString(payload));
        } catch (Exception ex) {
            event.setPayloadJson("{}");
        }
        outboxEventRepository.save(event);
    }

    @Transactional(readOnly = true)
    public List<NotificationDto> listMyNotifications(UserPrincipal principal) {
        String tenantId = TenantContext.getInstitutionId();
        return notificationRepository
                .findByInstitutionIdAndUserIdOrderByCreatedAtDesc(tenantId, principal.getUserId())
                .stream()
                .map(NotificationDto::from)
                .toList();
    }

    @Transactional
    public void markRead(String notificationId, UserPrincipal principal) {
        String tenantId = TenantContext.getInstitutionId();
        PlacementNotification n = notificationRepository
                .findByInstitutionIdAndUserIdAndId(tenantId, principal.getUserId(), notificationId)
                .orElseThrow(() -> DomainException.notFound("Notification not found."));
        n.setUnread(false);
        notificationRepository.save(n);
    }

    @Transactional
    public void markAllRead(UserPrincipal principal) {
        String tenantId = TenantContext.getInstitutionId();
        List<PlacementNotification> list = notificationRepository
                .findByInstitutionIdAndUserIdOrderByCreatedAtDesc(tenantId, principal.getUserId());
        list.forEach(n -> n.setUnread(false));
        notificationRepository.saveAll(list);
    }

    @Transactional(readOnly = true)
    public List<AnnouncementDto> listAnnouncements() {
        String tenantId = TenantContext.getInstitutionId();
        return announcementRepository.findByInstitutionIdAndActiveTrueOrderByPostedAtDesc(tenantId).stream()
                .map(AnnouncementDto::from)
                .toList();
    }

    @Transactional
    public AnnouncementDto publishAnnouncement(CreateAnnouncementRequest request) {
        String tenantId = TenantContext.getInstitutionId();
        Announcement ann = new Announcement();
        ann.setId("ann-" + UUID.randomUUID().toString().substring(0, 8));
        ann.setInstitutionId(tenantId);
        ann.setTitle(request.title().trim());
        ann.setBody(request.body().trim());
        ann.setPostedBy("Placement Cell");
        ann.setActive(true);
        ann.setPostedAt(Instant.now());
        return AnnouncementDto.from(announcementRepository.save(ann));
    }

    public record NotificationDto(
            String id,
            String title,
            String message,
            String timestamp,
            boolean unread,
            String targetScreen
    ) {
        public static NotificationDto from(PlacementNotification n) {
            return new NotificationDto(
                    n.getId(),
                    n.getTitle(),
                    n.getMessage(),
                    DATE_SHORT.format(n.getCreatedAt()),
                    n.isUnread(),
                    n.getTargetScreen()
            );
        }
    }

    public record AnnouncementDto(
            String id,
            String title,
            String body,
            String postedBy,
            String postedAt
    ) {
        public static AnnouncementDto from(Announcement a) {
            return new AnnouncementDto(
                    a.getId(),
                    a.getTitle(),
                    a.getBody(),
                    a.getPostedBy(),
                    DATE_SHORT.format(a.getPostedAt())
            );
        }
    }

    public record CreateAnnouncementRequest(
            @NotBlank @Size(max = 200) String title,
            @NotBlank @Size(max = 2000) String body
    ) {
    }
}
