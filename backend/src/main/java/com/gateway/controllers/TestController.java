package com.gateway.controllers;

import com.gateway.services.JobQueueService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/test")
@RequiredArgsConstructor
public class TestController {

    private final JobQueueService jobQueueService;

    @GetMapping("/jobs/status")
    public ResponseEntity<Map<String, Object>> getJobStatus() {
        return ResponseEntity.ok(jobQueueService.getJobStats());
    }
}
