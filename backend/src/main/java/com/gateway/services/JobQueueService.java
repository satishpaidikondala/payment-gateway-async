package com.gateway.services;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class JobQueueService {

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    public static final String QUEUE_PAYMENT = "queue:payment";
    public static final String QUEUE_WEBHOOK = "queue:webhook";
    public static final String QUEUE_REFUND = "queue:refund";

    public static final String STAT_PROCESSING = "stats:processing";
    public static final String STAT_COMPLETED = "stats:completed";
    public static final String STAT_FAILED = "stats:failed";
    public static final String STAT_WORKER_STATUS = "stats:worker_status";

    public void enqueuePayment(String paymentId) {
        enqueue(QUEUE_PAYMENT, Map.of("paymentId", paymentId));
        log.info("Enqueued payment job for id: {}", paymentId);
    }

    public void enqueueRefund(String refundId) {
        enqueue(QUEUE_REFUND, Map.of("refundId", refundId));
        log.info("Enqueued refund job for id: {}", refundId);
    }

    public void enqueueWebhook(UUID merchantId, String event, String payload, UUID webhookLogId) {
        Map<String, Object> data = new HashMap<>();
        data.put("merchantId", merchantId.toString());
        data.put("event", event);
        data.put("payload", payload);
        if (webhookLogId != null) {
            data.put("webhookLogId", webhookLogId.toString());
        }
        enqueue(QUEUE_WEBHOOK, data);
        log.info("Enqueued webhook job for merchant: {}, event: {}", merchantId, event);
    }

    private void enqueue(String queue, Map<String, Object> data) {
        try {
            String json = objectMapper.writeValueAsString(data);
            redisTemplate.opsForList().rightPush(queue, json);
        } catch (Exception e) {
            log.error("Failed to enqueue job to {}", queue, e);
            throw new RuntimeException("Failed to enqueue job", e);
        }
    }

    public void incrementStat(String key) {
        redisTemplate.opsForValue().increment(key);
    }

    public Map<String, Object> getJobStats() {
        Map<String, Object> stats = new HashMap<>();
        Long pendingPayment = redisTemplate.opsForList().size(QUEUE_PAYMENT);
        Long pendingWebhook = redisTemplate.opsForList().size(QUEUE_WEBHOOK);
        Long pendingRefund = redisTemplate.opsForList().size(QUEUE_REFUND);
        
        long totalPending = (pendingPayment != null ? pendingPayment : 0) +
                            (pendingWebhook != null ? pendingWebhook : 0) +
                            (pendingRefund != null ? pendingRefund : 0);

        String processingStr = redisTemplate.opsForValue().get(STAT_PROCESSING);
        String completedStr = redisTemplate.opsForValue().get(STAT_COMPLETED);
        String failedStr = redisTemplate.opsForValue().get(STAT_FAILED);
        String workerStatus = redisTemplate.opsForValue().get(STAT_WORKER_STATUS);

        stats.put("pending", totalPending);
        stats.put("processing", processingStr != null ? Integer.parseInt(processingStr) : 0);
        stats.put("completed", completedStr != null ? Integer.parseInt(completedStr) : 0);
        stats.put("failed", failedStr != null ? Integer.parseInt(failedStr) : 0);
        stats.put("worker_status", workerStatus != null ? workerStatus : "stopped");

        return stats;
    }
}
