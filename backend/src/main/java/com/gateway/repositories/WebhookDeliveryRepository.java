package com.gateway.repositories;

import com.gateway.models.WebhookDelivery;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Repository
public interface WebhookDeliveryRepository extends JpaRepository<WebhookDelivery, UUID> {
    
    // Find due webhooks (PENDING/FAILED and next_attempt <= now)
    List<WebhookDelivery> findByStatusInAndNextAttemptLessThanEqual(List<String> statuses, LocalDateTime now);
    
    List<WebhookDelivery> findByPaymentId(String paymentId);
}
