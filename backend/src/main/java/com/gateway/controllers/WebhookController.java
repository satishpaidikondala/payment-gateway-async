package com.gateway.controllers;

import com.gateway.dto.Dtos;
import com.gateway.models.Merchant;
import com.gateway.models.WebhookLog;
import com.gateway.repositories.WebhookLogRepository;
import com.gateway.services.JobQueueService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/webhooks")
@RequiredArgsConstructor
public class WebhookController {

    private final WebhookLogRepository webhookLogRepository;
    private final JobQueueService jobQueueService;

    @GetMapping
    public ResponseEntity<?> listWebhooks(
            HttpServletRequest httpRequest,
            @RequestParam(defaultValue = "10") int limit,
            @RequestParam(defaultValue = "0") int offset) {

        Merchant merchant = (Merchant) httpRequest.getAttribute("merchant");
        if (merchant == null) return error(HttpStatus.UNAUTHORIZED, "AUTHENTICATION_ERROR", "Authentication required");

        int page = offset / limit;
        Page<WebhookLog> logs = webhookLogRepository.findByMerchantId(merchant.getId(), PageRequest.of(page, limit));

        Map<String, Object> response = new HashMap<>();
        response.put("data", logs.getContent());
        response.put("total", logs.getTotalElements());
        response.put("limit", limit);
        response.put("offset", offset);

        return ResponseEntity.ok(response);
    }

    @PostMapping("/{webhookId}/retry")
    public ResponseEntity<?> retryWebhook(
            HttpServletRequest httpRequest,
            @PathVariable UUID webhookId) {
        
        Merchant merchant = (Merchant) httpRequest.getAttribute("merchant");
        if (merchant == null) return error(HttpStatus.UNAUTHORIZED, "AUTHENTICATION_ERROR", "Authentication required");

        WebhookLog logEntry = webhookLogRepository.findById(webhookId).orElse(null);
        if (logEntry == null) return error(HttpStatus.NOT_FOUND, "NOT_FOUND_ERROR", "Webhook log not found");
        
        if (!logEntry.getMerchantId().equals(merchant.getId())) {
             return error(HttpStatus.NOT_FOUND, "NOT_FOUND_ERROR", "Webhook log not found");
        }

        logEntry.setAttempts(0);
        logEntry.setStatus("pending");
        webhookLogRepository.save(logEntry);
        
        // Enqueue (using logId to retry)
        // jobQueueService.enqueueWebhook logs with logId to use existing entry
        jobQueueService.enqueueWebhook(logEntry.getMerchantId(), logEntry.getEvent(), logEntry.getPayload(), logEntry.getId());

        Map<String, Object> response = new HashMap<>();
        response.put("id", logEntry.getId());
        response.put("status", "pending");
        response.put("message", "Webhook retry scheduled");
        
        return ResponseEntity.ok(response);
    }
    
    private ResponseEntity<Dtos.ErrorResponse> error(HttpStatus status, String code, String desc) {
        return ResponseEntity.status(status).body(
            Dtos.ErrorResponse.builder()
                .error(Dtos.ErrorResponse.ErrorDetail.builder()
                    .code(code)
                    .description(desc)
                    .build())
                .build()
        );
    }
}
