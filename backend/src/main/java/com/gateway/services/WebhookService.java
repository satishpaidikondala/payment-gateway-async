package com.gateway.services;

import com.gateway.models.WebhookDelivery;
import com.gateway.models.Merchant;
import com.gateway.models.Payment;
import com.gateway.repositories.WebhookDeliveryRepository;
import com.gateway.repositories.MerchantRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

@Service
public class WebhookService {

    @Autowired
    private WebhookDeliveryRepository webhookRepository;
    
    @Autowired
    private MerchantRepository merchantRepository;

    private final RestTemplate restTemplate = new RestTemplate();

    @Value("${webhook.retry.intervals.test:false}")
    private boolean useTestIntervals;

    // Trigger webhook for a payment
    public void triggerWebhook(Payment payment) {
        Merchant merchant = merchantRepository.findById(payment.getMerchantId()).orElse(null);
        if (merchant == null || merchant.getWebhookUrl() == null || merchant.getWebhookUrl().isEmpty()) {
            return;
        }

        // Create initial delivery record
        WebhookDelivery delivery = new WebhookDelivery();
        delivery.setPaymentId(payment.getId());
        delivery.setUrl(merchant.getWebhookUrl());
        delivery.setStatus("PENDING");
        delivery.setPayload(createPayload(payment));
        delivery.setNextAttempt(LocalDateTime.now());
        
        webhookRepository.save(delivery);
        
        // Attempt immediate delivery (async ideally, but sync for simplicity first or use scheduler)
        // Let's rely on the scheduler for reliability, or try once immediately.
        // Trying immediately:
        attemptDelivery(delivery);
    }

    private String createPayload(Payment payment) {
        // Simple JSON construction
        return String.format("{\"payment_id\":\"%s\",\"order_id\":\"%s\",\"status\":\"%s\",\"amount\":%d,\"currency\":\"%s\"}",
                payment.getId(), payment.getOrderId(), payment.getStatus(), payment.getAmount(), payment.getCurrency());
    }

    @Scheduled(fixedDelay = 15000) // Check every 15s
    public void retryPendingWebhooks() {
        List<WebhookDelivery> dueWebhooks = webhookRepository.findByStatusInAndNextAttemptLessThanEqual(
                Arrays.asList("PENDING", "FAILED"), LocalDateTime.now());

        for (WebhookDelivery delivery : dueWebhooks) {
            attemptDelivery(delivery);
        }
    }

    private void attemptDelivery(WebhookDelivery delivery) {
        if (delivery.getAttemptCount() >= 5) {
            delivery.setStatus("FAILED");
            delivery.setNextAttempt(null);
            webhookRepository.save(delivery);
            return; // Stop retrying
        }

        delivery.setAttemptCount(delivery.getAttemptCount() + 1);

        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<String> request = new HttpEntity<>(delivery.getPayload(), headers);

            ResponseEntity<String> response = restTemplate.postForEntity(delivery.getUrl(), request, String.class);
            delivery.setResponseCode(response.getStatusCode().value());

            if (response.getStatusCode().is2xxSuccessful()) {
                delivery.setStatus("SUCCESS");
                delivery.setNextAttempt(null);
            } else {
                handleFailure(delivery);
            }
        } catch (Exception e) {
            delivery.setResponseCode(0); // 0 or specific error code
            handleFailure(delivery);
        }
        
        webhookRepository.save(delivery);
    }

    private void handleFailure(WebhookDelivery delivery) {
        delivery.setStatus("PENDING"); // Keep pending for retry
        
        // Backoff Logic
        int attempt = delivery.getAttemptCount();
        long delaySeconds = useTestIntervals ? 5 : (long) Math.pow(2, attempt) * 15; // 30s, 60s, 120s...
        // Test Interval: 5s constant
        
        delivery.setNextAttempt(LocalDateTime.now().plusSeconds(delaySeconds));
    }
}
