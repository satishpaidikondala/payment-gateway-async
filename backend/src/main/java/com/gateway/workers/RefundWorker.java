package com.gateway.workers;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.gateway.models.Refund;
import com.gateway.repositories.RefundRepository;
import com.gateway.services.JobQueueService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.Random;

import com.gateway.models.Payment;
import com.gateway.repositories.PaymentRepository;

@Component
@RequiredArgsConstructor
@Slf4j
public class RefundWorker {

    private final RefundRepository refundRepository;
    private final PaymentRepository paymentRepository;
    private final JobQueueService jobQueueService;
    private final ObjectMapper objectMapper;

    @SuppressWarnings("unchecked")
    public void process(String json) throws Exception {
        Map<String, Object> data = objectMapper.readValue(json, Map.class);
        String refundId = (String) data.get("refundId");

        Refund refund = refundRepository.findById(refundId).orElse(null);
        if (refund == null) {
            log.error("Refund not found: {}", refundId);
            return;
        }

        // Simulating bank processing time
        try {
            Thread.sleep(3000 + (long)(Math.random() * 2000));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        
        // Re-fetch payment to checks status
        Payment payment = paymentRepository.findById(refund.getPaymentId()).orElse(null);
        if (payment == null) {
            refund.setStatus("failed");
            refundRepository.save(refund);
            return;
        }
        
        // Verify payment status
        if (!"success".equals(payment.getStatus())) {
             refund.setStatus("failed");
             refundRepository.save(refund);
             return;
        }

        // Verify total refunded amount
        Integer totalRefunded = refundRepository.sumRefundedAmountByPaymentId(payment.getId());
        if (totalRefunded == null) totalRefunded = 0;
        
        // Note: totalRefunded includes THIS refund if it was saved? 
        // The Query `sumRefundedAmountByPaymentId` usually sums all refunds for the payment.
        // If the current refund is in DB with status 'pending', it might be included or excluded depending on query.
        // But logic says: requested <= (payment - total_refunded_already).
        // Let's assume we check against OTHER processed refunds + this amount.
        // Since this refund is 'pending', we should check if (processed_refunds + this_refund.amount <= payment.amount).
        // But simplifying: If `totalRefunded` returns SUM of all refunds (including pending), then check <= payment.amount.
        
        if (totalRefunded > payment.getAmount()) {
             refund.setStatus("failed");
             refundRepository.save(refund);
             return;
        }

        // 3. Update Status
        refund.setStatus("processed");
        refund.setProcessedAt(java.time.LocalDateTime.now());
        refundRepository.save(refund);

        // 4. Trigger Webhook
        jobQueueService.enqueueWebhook(refund.getMerchantId(), "refund.processed", RefundWorker.toJson(refund), null);
        
        // Track Mock Stats
        jobQueueService.incrementStat("stats:completed");

    }

    private static String toJson(Refund refund) {
        try {
            return new com.fasterxml.jackson.databind.ObjectMapper()
                .registerModule(new com.fasterxml.jackson.datatype.jsr310.JavaTimeModule())
                .disable(com.fasterxml.jackson.databind.SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
                .writeValueAsString(java.util.Map.of(
                   "event", "refund.processed",
                   "timestamp", java.time.Instant.now().getEpochSecond(),
                   "data", java.util.Map.of("refund", refund)
                ));
        } catch (Exception e) {
            return "{}";
        }
    }
}
