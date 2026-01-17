package com.gateway.controllers;

import com.gateway.dto.Dtos;
import com.gateway.models.Merchant;
import com.gateway.models.Payment;
import com.gateway.models.Refund;
import com.gateway.repositories.PaymentRepository;
import com.gateway.repositories.RefundRepository;
import com.gateway.services.JobQueueService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.security.SecureRandom;
import java.util.Map;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class RefundController {

    private final PaymentRepository paymentRepository;
    private final RefundRepository refundRepository;
    private final JobQueueService jobQueueService;
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final String CHARACTERS = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz";

    @PostMapping("/payments/{paymentId}/refunds")
    public ResponseEntity<?> createRefund(
            HttpServletRequest httpRequest,
            @PathVariable String paymentId,
            @RequestBody Map<String, Object> body) {

        Merchant merchant = (Merchant) httpRequest.getAttribute("merchant");
        if (merchant == null) return error(HttpStatus.UNAUTHORIZED, "AUTHENTICATION_ERROR", "Authentication required");

        Payment payment = paymentRepository.findById(paymentId).orElse(null);
        if (payment == null) return error(HttpStatus.NOT_FOUND, "NOT_FOUND_ERROR", "Payment not found");

        if (!payment.getMerchantId().equals(merchant.getId())) {
             return error(HttpStatus.NOT_FOUND, "NOT_FOUND_ERROR", "Payment not found");
        }

        if (!"success".equals(payment.getStatus())) {
            return error(HttpStatus.BAD_REQUEST, "BAD_REQUEST_ERROR", "Payment not in capturable/success state");
        }

        Object amountObj = body.get("amount");
        if (!(amountObj instanceof Integer)) {
             return error(HttpStatus.BAD_REQUEST, "BAD_REQUEST_ERROR", "Invalid amount");
        }
        Integer amount = (Integer) amountObj;
        String reason = (String) body.get("reason");

        if (amount <= 0) {
            return error(HttpStatus.BAD_REQUEST, "BAD_REQUEST_ERROR", "Invalid amount");
        }

        Integer totalRefunded = refundRepository.sumRefundedAmountByPaymentId(paymentId);
        if (totalRefunded == null) totalRefunded = 0;

        if (amount + totalRefunded > payment.getAmount()) {
            return error(HttpStatus.BAD_REQUEST, "BAD_REQUEST_ERROR", "Refund amount exceeds available amount");
        }

        Refund refund = new Refund();
        refund.setId(generateRefundId());
        refund.setPaymentId(paymentId);
        refund.setMerchantId(merchant.getId());
        refund.setAmount(amount);
        refund.setReason(reason);
        refund.setStatus("pending");
        
        refund = refundRepository.save(refund);

        jobQueueService.enqueueRefund(refund.getId());

        return new ResponseEntity<>(refund, HttpStatus.CREATED);
    }

    @GetMapping("/refunds/{refundId}")
    public ResponseEntity<?> getRefund(
            HttpServletRequest httpRequest,
            @PathVariable String refundId) {
        
        Merchant merchant = (Merchant) httpRequest.getAttribute("merchant");
        if (merchant == null) return error(HttpStatus.UNAUTHORIZED, "AUTHENTICATION_ERROR", "Authentication required");

        Refund refund = refundRepository.findById(refundId).orElse(null);
        if (refund == null) return error(HttpStatus.NOT_FOUND, "NOT_FOUND_ERROR", "Refund not found");

        if (!refund.getMerchantId().equals(merchant.getId())) {
            return error(HttpStatus.NOT_FOUND, "NOT_FOUND_ERROR", "Refund not found");
        }

        return ResponseEntity.ok(refund);
    }
    
    private String generateRefundId() {
        StringBuilder sb = new StringBuilder("rfnd_");
        for (int i = 0; i < 16; i++) {
            sb.append(CHARACTERS.charAt(RANDOM.nextInt(CHARACTERS.length())));
        }
        return sb.toString();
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
