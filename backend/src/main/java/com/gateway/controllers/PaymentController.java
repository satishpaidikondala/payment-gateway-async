package com.gateway.controllers;

import com.gateway.dto.Dtos;
import com.gateway.models.Merchant;
import com.gateway.models.Order;
import com.gateway.models.Payment;
import com.gateway.services.OrderService;
import com.gateway.services.PaymentService;
import com.gateway.services.ValidationService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/payments")
public class PaymentController {

    @Autowired
    private PaymentService paymentService;

    @Autowired
    private OrderService orderService;

    @Autowired
    private ValidationService validationService;

    @Autowired
    private com.gateway.repositories.IdempotencyKeyRepository idempotencyKeyRepository;

    @Autowired
    private com.fasterxml.jackson.databind.ObjectMapper objectMapper;

    @PostMapping
    public ResponseEntity<?> createPayment(
            HttpServletRequest httpRequest,
            @RequestBody Dtos.PaymentRequest request) {
        
        Merchant merchant = (Merchant) httpRequest.getAttribute("merchant");
        String idempotencyKey = httpRequest.getHeader("Idempotency-Key");

        // Idempotency Check
        if (idempotencyKey != null && merchant != null) {
            com.gateway.models.IdempotencyKeyId keyId = new com.gateway.models.IdempotencyKeyId(idempotencyKey, merchant.getId());
            com.gateway.models.IdempotencyKey keyRecord = idempotencyKeyRepository.findById(keyId).orElse(null);
            
            if (keyRecord != null) {
                if (keyRecord.getExpiresAt().isAfter(java.time.LocalDateTime.now())) {
                    try {
                        Dtos.PaymentResponse cachedResponse = objectMapper.readValue(keyRecord.getResponse(), Dtos.PaymentResponse.class);
                        return new ResponseEntity<>(cachedResponse, HttpStatus.CREATED);
                    } catch (Exception e) {
                        // Failed to parse cached response, ignoring logic to allow new processing
                    }
                } else {
                    idempotencyKeyRepository.delete(keyRecord);
                }
            }
        }

        Merchant finalMerchant = merchant;

        Order order = orderService.getOrder(request.getOrderId());
        if (order == null) {
            return error(HttpStatus.NOT_FOUND, "NOT_FOUND_ERROR", "Order not found");
        }

        if (merchant != null && !order.getMerchantId().equals(merchant.getId())) {
             return error(HttpStatus.NOT_FOUND, "NOT_FOUND_ERROR", "Order not found");
        }

        if ("upi".equals(request.getMethod())) {
            if (!validationService.validateVPA(request.getVpa())) {
                return error(HttpStatus.BAD_REQUEST, "INVALID_VPA", "Invalid VPA format");
            }
        } else if ("card".equals(request.getMethod())) {
            if (request.getCard() == null) {
                return error(HttpStatus.BAD_REQUEST, "INVALID_CARD", "Card details missing");
            }
            if (!validationService.validateLuhn(request.getCard().getNumber())) {
                return error(HttpStatus.BAD_REQUEST, "INVALID_CARD", "Card validation failed");
            }
            if (!validationService.validateExpiry(request.getCard().getExpiryMonth(), request.getCard().getExpiryYear())) {
                 return error(HttpStatus.BAD_REQUEST, "EXPIRED_CARD", "Card expiry date invalid");
            }
        } else {
             return error(HttpStatus.BAD_REQUEST, "BAD_REQUEST_ERROR", "Invalid payment method");
        }

        try {
            Dtos.PaymentResponse paymentResponse = paymentService.processPayment(order, request);
            
            // Save Idempotency Key
            if (idempotencyKey != null && finalMerchant != null) {
                try {
                    com.gateway.models.IdempotencyKey newKey = new com.gateway.models.IdempotencyKey();
                    newKey.setKey(idempotencyKey);
                    newKey.setMerchantId(finalMerchant.getId());
                    newKey.setResponse(objectMapper.writeValueAsString(paymentResponse));
                    newKey.setExpiresAt(java.time.LocalDateTime.now().plusHours(24));
                    idempotencyKeyRepository.save(newKey);
                } catch (Exception e) {
                    System.err.println("Failed to save idempotency key: " + e.getMessage());
                }
            }

            return new ResponseEntity<>(paymentResponse, HttpStatus.CREATED);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getPayment(@PathVariable String id) {
        Payment payment = paymentService.getPayment(id);
        if (payment == null) {
             return error(HttpStatus.NOT_FOUND, "NOT_FOUND_ERROR", "Payment not found");
        }
        return ResponseEntity.ok(Dtos.toPaymentResponse(payment));
    }

    @GetMapping
    public ResponseEntity<?> getPayments(HttpServletRequest httpRequest) {
         Merchant merchant = (Merchant) httpRequest.getAttribute("merchant");
         if (merchant == null) {
             return error(HttpStatus.UNAUTHORIZED, "AUTHENTICATION_ERROR", "Authentication required");
         }
         
         java.util.List<Payment> payments = paymentService.getPayments(merchant.getId());
         java.util.List<Dtos.PaymentResponse> responseList = payments.stream()
                 .map(Dtos::toPaymentResponse)
                 .collect(java.util.stream.Collectors.toList());
         
         return ResponseEntity.ok(responseList);
    }
    
    @PostMapping("/{paymentId}/capture")
    public ResponseEntity<?> capturePayment(
            HttpServletRequest httpRequest,
            @PathVariable String paymentId,
            @RequestBody(required = false) java.util.Map<String, Object> body) {
            
        Merchant merchant = (Merchant) httpRequest.getAttribute("merchant");
        if (merchant == null) return error(HttpStatus.UNAUTHORIZED, "AUTHENTICATION_ERROR", "Authentication required");
        
        Payment payment = paymentService.getPayment(paymentId);
         if (payment == null || !payment.getMerchantId().equals(merchant.getId())) {
             return error(HttpStatus.NOT_FOUND, "NOT_FOUND_ERROR", "Payment not found");
         }
         
         if (!"success".equals(payment.getStatus())) {
             return error(HttpStatus.BAD_REQUEST, "BAD_REQUEST_ERROR", "Payment not in capturable state");
         }
         
         payment = paymentService.capturePayment(paymentId);
         return ResponseEntity.ok(Dtos.toPaymentResponse(payment));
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
