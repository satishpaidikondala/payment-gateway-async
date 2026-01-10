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

    @PostMapping
    public ResponseEntity<?> createPayment(
            HttpServletRequest httpRequest,
            @RequestBody Dtos.PaymentRequest request) {
        
        // Note: For public checkout, we might look for 'merchant' attribute. 
        // IF missing (public call), we must validate order exists and use its merchant.
        
        Merchant merchant = (Merchant) httpRequest.getAttribute("merchant");
        // Logic to support public payments from checkout page
        // The requirements say "Checkout Page needs to make unauthenticated API calls"
        // So we should handle the case where merchant is null but order_id is valid.

        Order order = orderService.getOrder(request.getOrderId());
        if (order == null) {
            return error(HttpStatus.NOT_FOUND, "NOT_FOUND_ERROR", "Order not found");
        }

        // If authenticated, check ownership
        if (merchant != null && !order.getMerchantId().equals(merchant.getId())) {
             return error(HttpStatus.NOT_FOUND, "NOT_FOUND_ERROR", "Order not found");
        }

        // Validate Method Fields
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
            // Process payment (simulated)
            Dtos.PaymentResponse paymentResponse = paymentService.processPayment(order, request);
            
            return new ResponseEntity<>(paymentResponse, HttpStatus.CREATED);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getPayment(@PathVariable String id) {
        // Allowing public access for polling from checkout page?
        // Requirement: "Poll /api/v1/payments/{payment_id} ... Checkout Page API Authentication: Public Endpoints"
        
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
    
    // mapToResponse removed in favor of Dtos.toPaymentResponse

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
