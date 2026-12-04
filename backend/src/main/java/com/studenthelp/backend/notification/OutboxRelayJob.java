package com.studenthelp.backend.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
public class OutboxRelayJob {

    private static final Logger log = LoggerFactory.getLogger(OutboxRelayJob.class);
    private static final int MAX_RETRIES = 3;

    private final OutboxEventRepository outboxRepository;

    public OutboxRelayJob(OutboxEventRepository outboxRepository) {
        this.outboxRepository = outboxRepository;
    }

    @Scheduled(fixedDelayString = "${app.outbox.poll-delay-ms:15000}")
    @Transactional
    public int processPendingEvents() {
        List<OutboxEvent> pending = outboxRepository.findTop50ByStatusOrderByCreatedAtAsc("PENDING");
        if (pending.isEmpty()) {
            return 0;
        }
        int processed = 0;
        for (OutboxEvent event : pending) {
            try {
                // External email/SMS provider is TBD (PRD Sec 16); in-app notifications are already committed.
                log.debug("Outbox event dispatched id={} tenant={} type={}",
                        event.getId(), event.getInstitutionId(), event.getEventType());
                event.setStatus("SENT");
                processed++;
            } catch (Exception ex) {
                int nextRetry = event.getRetryCount() + 1;
                event.setRetryCount(nextRetry);
                if (nextRetry >= MAX_RETRIES) {
                    event.setStatus("FAILED");
                }
                log.warn("Outbox dispatch failed id={} attempt={}", event.getId(), nextRetry, ex);
            }
        }
        outboxRepository.saveAll(pending);
        return processed;
    }
}
