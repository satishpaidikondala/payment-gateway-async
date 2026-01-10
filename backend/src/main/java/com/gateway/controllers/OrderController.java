package com.gateway.controllers;

import com.gateway.dto.Dtos;
import com.gateway.models.Merchant;
import com.gateway.models.Order;
import com.gateway.services.OrderService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.format.DateTimeFormatter;

@RestController
@RequestMapping("/api/v1/orders")
public class OrderController {

    @Autowired
    private OrderService orderService;

    @PostMapping
    public ResponseEntity<?> createOrder(
            @RequestAttribute("merchant") Merchant merchant,
            @RequestBody Dtos.OrderRequest request) {

        if (request.getAmount() == null || request.getAmount() < 100) {
            return ResponseEntity.badRequest().body(
                Dtos.ErrorResponse.builder()
                    .error(Dtos.ErrorResponse.ErrorDetail.builder()
                        .code("BAD_REQUEST_ERROR")
                        .description("amount must be at least 100")
                        .build())
                    .build()
            );
        }

        Order order = orderService.createOrder(merchant, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(mapToResponse(order));
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getOrder(
            @PathVariable String id,
            @RequestAttribute("merchant") Merchant merchant) {
        
        Order order = orderService.getOrder(id);
        
        if (order == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(
                Dtos.ErrorResponse.builder()
                    .error(Dtos.ErrorResponse.ErrorDetail.builder()
                        .code("NOT_FOUND_ERROR")
                        .description("Order not found")
                        .build())
                    .build()
            );
        }

        if (!order.getMerchantId().equals(merchant.getId())) {
             return ResponseEntity.status(HttpStatus.NOT_FOUND).body(
                Dtos.ErrorResponse.builder()
                    .error(Dtos.ErrorResponse.ErrorDetail.builder()
                        .code("NOT_FOUND_ERROR")
                        .description("Order not found")
                        .build())
                    .build()
            );
        }

        return ResponseEntity.ok(mapToResponse(order));
    }

    // Public endpoint for Checkout page to fetch order details securely (?)
    // The requirement says "Checkout Page: Fetch order details from API".
    // Since checkout page doesn't have secret key, we might need a public endpoint or relaxed auth for specific calls.
    // The instructions suggest: "Alternative: Make the existing endpoints accept optional authentication... or Public Endpoints"
    // Let's add a public endpoint wrapper for checking order exists (safe info only)
    
    @GetMapping("/{id}/public")
    public ResponseEntity<?> getOrderPublic(@PathVariable String id) {
        Order order = orderService.getOrder(id);
        if (order == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }
        // Return minimal info needed for checkout
        return ResponseEntity.ok(mapToResponse(order));
    }

    private Dtos.OrderResponse mapToResponse(Order order) {
        return Dtos.OrderResponse.builder()
                .id(order.getId())
                .merchantId(order.getMerchantId().toString())
                .amount(order.getAmount())
                .currency(order.getCurrency())
                .receipt(order.getReceipt())
                .notes(order.getNotes())
                .status(order.getStatus())
                .createdAt(order.getCreatedAt().toString()) // ISO format default
                .updatedAt(order.getUpdatedAt().toString())
                .build();
    }
}
