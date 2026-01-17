package com.gateway.repositories;

import com.gateway.models.WebhookLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;
import java.util.List;
import java.time.LocalDateTime;

@Repository
public interface WebhookLogRepository extends JpaRepository<WebhookLog, UUID> {
    Page<WebhookLog> findAll(Pageable pageable);
    
    List<WebhookLog> findByStatusAndNextRetryAtBefore(String status, LocalDateTime timestamp);
    
    Page<WebhookLog> findByMerchantId(UUID merchantId, Pageable pageable);
}
