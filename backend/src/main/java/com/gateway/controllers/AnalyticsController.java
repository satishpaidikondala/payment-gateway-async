package com.gateway.controllers;

import com.gateway.dto.Dtos;
import com.gateway.models.Merchant;
import com.gateway.models.Payment;
import com.gateway.services.PaymentService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.HashMap;

@RestController
@RequestMapping("/api/v1/analytics")
public class AnalyticsController {

    @Autowired
    private PaymentService paymentService;

    @GetMapping
    public ResponseEntity<?> getStats(HttpServletRequest httpRequest) {
        Merchant merchant = (Merchant) httpRequest.getAttribute("merchant");
        if (merchant == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        List<Payment> payments = paymentService.getPayments(merchant.getId());

        int totalTransactions = payments.size();
        long totalAmount = 0;
        int successfulParams = 0;

        for (Payment p : payments) {
            if ("success".equalsIgnoreCase(p.getStatus())) {
                totalAmount += p.getAmount();
                successfulParams++;
            }
        }

        double successRate = totalTransactions == 0 ? 0 : ((double) successfulParams / totalTransactions) * 100;

        Map<String, Object> stats = new HashMap<>();
        stats.put("total_transactions", totalTransactions);
        stats.put("total_amount", totalAmount / 100.0); // Convert paise to currency units for display? Or frontend does it? 
                                                        // Frontend requirement says "₹5,00,000". If DB has 50000000 paise.
                                                        // Let's send raw units or formatted? Frontend usually expects raw. 
                                                        // Wait, Frontend example "₹5,00,000". 
                                                        // Detailed Requirement: "Calculate total-amount from the sum of all successful payment amounts".
                                                        // If I send paise, frontend should divide by 100. 
                                                        // I'll send raw paise and a formatted string?
                                                        // Let's send raw "total_amount_paise" and let frontend handle, or just "total_amount".
        stats.put("total_amount", totalAmount); // Sending in paise as per standard
        stats.put("success_rate", Math.round(successRate * 10.0) / 10.0); // 1 decimal place

        return ResponseEntity.ok(stats);
    }
}
