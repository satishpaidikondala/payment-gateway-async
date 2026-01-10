package com.gateway.controllers;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/test/webhook-receiver")
public class MockWebhookReceiverController {

    public static final List<String> RECEIVED_PAYLOADS = new ArrayList<>();

    @PostMapping
    public ResponseEntity<String> receiveWebhook(@RequestBody Map<String, Object> payload) {
        System.out.println("Received Webhook: " + payload);
        RECEIVED_PAYLOADS.add(payload.toString());
        
        // Randomly simulate failure for retry testing if needed?
        // For now, always success.
        return ResponseEntity.ok("Received");
    }

    @GetMapping
    public List<String> getReceived() {
        return RECEIVED_PAYLOADS;
    }
    
    @DeleteMapping
    public void clear() {
        RECEIVED_PAYLOADS.clear();
    }
}
