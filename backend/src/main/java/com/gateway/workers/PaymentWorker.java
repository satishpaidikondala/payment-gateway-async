package com.gateway.workers;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.gateway.models.Payment;
import com.gateway.repositories.PaymentRepository;
import com.gateway.services.JobQueueService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Random;

@Component
@RequiredArgsConstructor
@Slf4j
public class PaymentWorker {

    private final PaymentRepository paymentRepository;
    private final JobQueueService jobQueueService;
    private final ObjectMapper objectMapper;

    @Value("${TEST_MODE:false}")
    private boolean testMode;

    @Value("${TEST_PAYMENT_SUCCESS:true}")
    private boolean testPaymentSuccess;

    @Value("${TEST_PROCESSING_DELAY:1000}")
    private long testProcessingDelay;

    @SuppressWarnings("unchecked")
    public void process(String json) throws Exception {
        Map<String, Object> data = objectMapper.readValue(json, Map.class);
        String paymentId = (String) data.get("paymentId");

        Payment payment = paymentRepository.findById(paymentId).orElse(null);
        if (payment == null) {
            log.error("Payment not found: {}", paymentId);
            return;
        }

        // Simulating processing latency
        if (testMode) {
            Thread.sleep(testProcessingDelay);
        } else {
            // Random connection time 5-10s
            long delay = 5000 + new Random().nextInt(5000);
            Thread.sleep(delay);
        }

        // Determine transaction status logic
        boolean success;
        if (testMode) {
            success = testPaymentSuccess;
        } else {
            if ("upi".equalsIgnoreCase(payment.getMethod())) {
                success = Math.random() < 0.90;
            } else {
                success = Math.random() < 0.95;
            }
        }

        if (success) {
            payment.setStatus("success");
        } else {
            payment.setStatus("failed");
            payment.setErrorCode("PROCESSING_ERROR");
            payment.setErrorDescription("Payment processing failed randomly.");
        }
        
        paymentRepository.save(payment);
        
        // Enqueue Webhook
        String event = success ? "payment.success" : "payment.failed";
        
        Map<String, Object> payloadData = Map.of("payment", payment);
        Map<String, Object> payload = Map.of(
            "event", event,
            "timestamp", System.currentTimeMillis() / 1000,
            "data", payloadData
        );
        String payloadJson = objectMapper.writeValueAsString(payload);
        
        // Only enqueue if merchant has webhook_url?
        // Worker requirement: "Fetch merchant details... Retrieve webhook_url (must be configured, skip if NULL)".
        // But the PaymentWorker enqueues the job. The WebhookWorker checks the URL.
        // Requirement for PaymentWorker says: "Enqueue a webhook delivery job... Include payment data".
        // It doesn't say "check logic here". I'll let WebhookWorker handle the "skip if NULL" logic to keep this clean.
        jobQueueService.enqueueWebhook(payment.getMerchantId(), event, payloadJson, null);
    }
}
