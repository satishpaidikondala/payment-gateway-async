package com.gateway.controllers;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

@RestController
public class HealthController {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @GetMapping("/health")
    public Map<String, Object> health() {
        Map<String, Object> response = new HashMap<>();
        response.put("status", "healthy");
        
        try {
            jdbcTemplate.execute("SELECT 1");
            response.put("database", "connected");
        } catch (Exception e) {
            response.put("database", "disconnected");
        }
        
        // Requirements for Deliverable 2 mention Redis/Worker, but for Deliverable 1 we can omit or mock them.
        // The spec say: "For Deliverable 2 ... include Redis and worker status"
        // Since we are likely in Deliv 1 phase based on context, I'll stick to basic requirements
        // but adding placeholders if needed for stricter checks. 
        // Spec says: "Return exactly the specified JSON structure".
        // Response 200: { "status": "healthy", "database": "connected", "timestamp": ... }
        
        response.put("timestamp", Instant.now().toString());
        return response;
    }
}
