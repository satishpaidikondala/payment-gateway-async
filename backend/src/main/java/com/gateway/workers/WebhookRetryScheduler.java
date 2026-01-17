package com.gateway.workers;

import com.gateway.models.WebhookLog;
import com.gateway.repositories.WebhookLogRepository;
import com.gateway.services.JobQueueService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

@Component
@EnableScheduling
@RequiredArgsConstructor
@Slf4j
public class WebhookRetryScheduler {

    @Value("${APP_TYPE:api}")
    private String appType;

    private final WebhookLogRepository webhookLogRepository;
    private final JobQueueService jobQueueService;

    @Scheduled(fixedDelay = 10000)
    public void scheduleRetries() {
        if (!"worker".equalsIgnoreCase(appType)) {
            return;
        }

        try {
            LocalDateTime now = LocalDateTime.now();
            List<WebhookLog> pendingRetries = webhookLogRepository.findByStatusAndNextRetryAtBefore("pending", now);

            for (WebhookLog logEntry : pendingRetries) {
                // To prevent double scheduling, we could check if it's already in queue?
                // But Redis queue doesn't easily support "contains".
                // We rely on "next_retry_at" being updated.
                // BUT wait, if we pick it up here, we should probably update "next_retry_at" to future or mark as "queued"?
                // If we don't, the next schedule (10s later) might pick it up again if it's still in queue waiting.
                // Strategy: Update next_retry_at to null or some future provisional time, or add a "queued" status?
                // Requirement only has 'pending', 'success', 'failed'.
                // If I keep 'pending' and 'next_retry_at' < now, it will be picked up again.
                // The Worker updates `next_retry_at` AFTER attempt.
                // So I MUST minimize the window or lock it.
                // Simple workaround: Update `next_retry_at` to `now + 5 min` (safety buffer) immediately?
                // Or just enqueue and assume it will be processed.
                // Ideally, I should update `next_retry_at` here to prevent re-enqueueing.
                
                log.info("Scheduling retry for webhook log: {}", logEntry.getId());
                
                // Enqueue
                jobQueueService.enqueueWebhook(logEntry.getMerchantId(), logEntry.getEvent(), logEntry.getPayload(), logEntry.getId());
                
                // Update next_retry_at to avoid re-scheduling immediately. 
                // Set it to null or future? Worker will set it again if it fails.
                // If I set to null, it won't be picked up.
                // If worker fails, it sets it.
                // If worker succeeds, it sets it to null or status success.
                // So setting to null here is risky if job is lost (Redis crash).
                // Safest: Set to now + 5 minutes. If worker runs, it updates it properly. If worker dies, we retry in 5 mins.
                
                logEntry.setNextRetryAt(now.plusMinutes(5));
                webhookLogRepository.save(logEntry);
            }
        } catch (Exception e) {
            log.error("Error scheduling retries", e);
        }
    }
}
