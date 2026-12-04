package com.studenthelp.backend.audit;

import com.studenthelp.backend.tenant.TenantContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

@Service
public class AuditService {

    private static final DateTimeFormatter IST_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm 'IST'").withZone(ZoneId.of("Asia/Kolkata"));

    private final AuditEventRepository repository;

    public AuditService(AuditEventRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public AuditEvent record(
            String actorUserId,
            String actorLabel,
            AuditAction action,
            String targetRecord,
            String details
    ) {
        return recordWithResult(TenantContext.getInstitutionId(), actorUserId, actorLabel, action, targetRecord, details, "SUCCESS");
    }

    @Transactional
    public AuditEvent recordWithResult(
            String institutionId,
            String actorUserId,
            String actorLabel,
            AuditAction action,
            String targetRecord,
            String details,
            String result
    ) {
        AuditEvent event = new AuditEvent();
        event.setId("aud-" + UUID.randomUUID().toString().substring(0, 8));
        event.setInstitutionId(institutionId);
        event.setActorUserId(actorUserId);
        event.setActorLabel(actorLabel);
        event.setAction(action);
        event.setTargetRecord(targetRecord);
        event.setDetails(details);
        event.setResult(result);
        event.setCreatedAt(Instant.now());
        return repository.save(event);
    }

    @Transactional(readOnly = true)
    public List<AuditEventDto> listForTenant(AuditAction action, String search) {
        String tenantId = TenantContext.getInstitutionId();
        List<AuditEvent> events = action != null
                ? repository.findByInstitutionIdAndActionOrderByCreatedAtDesc(tenantId, action)
                : repository.findByInstitutionIdOrderByCreatedAtDesc(tenantId);

        String normalizedSearch = search == null ? "" : search.trim().toLowerCase();
        return events.stream()
                .filter(e -> normalizedSearch.isEmpty()
                        || e.getActorLabel().toLowerCase().contains(normalizedSearch)
                        || e.getTargetRecord().toLowerCase().contains(normalizedSearch)
                        || e.getDetails().toLowerCase().contains(normalizedSearch))
                .map(AuditEventDto::from)
                .toList();
    }

    public record AuditEventDto(
            String id,
            String timestamp,
            String actor,
            AuditAction action,
            String targetRecord,
            String details,
            String result
    ) {
        public static AuditEventDto from(AuditEvent event) {
            return new AuditEventDto(
                    event.getId(),
                    IST_FORMATTER.format(event.getCreatedAt()),
                    event.getActorLabel(),
                    event.getAction(),
                    event.getTargetRecord(),
                    event.getDetails(),
                    event.getResult()
            );
        }
    }
}
