package com.gateway.workers;

import com.gateway.services.JobQueueService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Component
@RequiredArgsConstructor
@Slf4j
public class WorkerRunner implements CommandLineRunner {

    @Value("${APP_TYPE:api}")
    private String appType;

    private final StringRedisTemplate redisTemplate;
    private final PaymentWorker paymentWorker;
    private final WebhookWorker webhookWorker;
    private final RefundWorker refundWorker;

    private final ExecutorService executor = Executors.newFixedThreadPool(3);
    private volatile boolean running = true;

    @Override
    public void run(String... args) throws Exception {
        if (!"worker".equalsIgnoreCase(appType)) {
            return;
        }

        log.info("Starting Worker Service...");
        redisTemplate.opsForValue().set(JobQueueService.STAT_WORKER_STATUS, "running");

        // Start 3 threads for polling each queue
        executor.submit(() -> processQueue(JobQueueService.QUEUE_PAYMENT, paymentWorker::process));
        executor.submit(() -> processQueue(JobQueueService.QUEUE_WEBHOOK, webhookWorker::process));
        executor.submit(() -> processQueue(JobQueueService.QUEUE_REFUND, refundWorker::process));

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            running = false;
            redisTemplate.opsForValue().set(JobQueueService.STAT_WORKER_STATUS, "stopped");
            executor.shutdown();
        }));
    }

    @FunctionalInterface
    interface JobProcessor {
        void process(String json) throws Exception;
    }

    private void processQueue(String queue, JobProcessor processor) {
        while (running) {
            try {
                String jobJson = redisTemplate.opsForList().leftPop(queue, Duration.ofSeconds(2));
                if (jobJson != null) {
                    incrementStats(JobQueueService.STAT_PROCESSING);
                    try {
                        processor.process(jobJson);
                        incrementStats(JobQueueService.STAT_COMPLETED);
                    } catch (Exception e) {
                        log.error("Error processing job from {}: {}", queue, e.getMessage(), e);
                        incrementStats(JobQueueService.STAT_FAILED);
                    } finally {
                        decrementStats(JobQueueService.STAT_PROCESSING);
                    }
                }
            } catch (Exception e) {
                if (running) {
                    log.error("Error polling queue {}", queue, e);
                    try { Thread.sleep(1000); } catch (InterruptedException ie) {}
                }
            }
        }
    }

    private void incrementStats(String key) {
        redisTemplate.opsForValue().increment(key);
    }
    
    private void decrementStats(String key) {
        redisTemplate.opsForValue().decrement(key);
    }
}
