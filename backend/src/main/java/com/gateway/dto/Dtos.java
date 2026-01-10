package com.gateway.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import lombok.Builder;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.util.Map;

public class Dtos {

    @Data
    public static class OrderRequest {
        private Integer amount;
        private String currency;
        private String receipt;
        private Map<String, Object> notes;
    }

    @Data
    @Builder
    public static class OrderResponse {
        private String id;
        @JsonProperty("merchant_id")
        private String merchantId;
        private Integer amount;
        private String currency;
        private String receipt;
        private Map<String, Object> notes;
        private String status;
        @JsonProperty("created_at")
        private String createdAt;
        @JsonProperty("updated_at")
        private String updatedAt;
    }

    @Data
    public static class PaymentRequest {
        @JsonProperty("order_id")
        private String orderId;
        private String method;
        private String vpa;
        private CardDto card;
    }

    @Data
    public static class CardDto {
        private String number;
        @JsonProperty("expiry_month")
        private String expiryMonth;
        @JsonProperty("expiry_year")
        private String expiryYear;
        private String cvv;
        @JsonProperty("holder_name")
        private String holderName;
    }

    @Data
    @Builder
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class PaymentResponse {
        private String id;
        @JsonProperty("order_id")
        private String orderId;
        private Integer amount;
        private String currency;
        private String method;
        private String status;
        private String vpa;
        @JsonProperty("card_network")
        private String cardNetwork;
        @JsonProperty("card_last4")
        private String cardLast4;
        @JsonProperty("created_at")
        private String createdAt;
        @JsonProperty("updated_at")
        private String updatedAt;
        @JsonProperty("error_code")
        private String errorCode;
        @JsonProperty("error_description")
        private String errorDescription;
    }

    @Data
    @Builder
    public static class ErrorResponse {
        private ErrorDetail error;

        @Data
        @Builder
        public static class ErrorDetail {
            private String code;
            private String description;
        }
    }
    public static PaymentResponse toPaymentResponse(com.gateway.models.Payment payment) {
        return PaymentResponse.builder()
                .id(payment.getId())
                .orderId(payment.getOrderId())
                .amount(payment.getAmount())
                .currency(payment.getCurrency())
                .method(payment.getMethod())
                .status(payment.getStatus())
                .vpa(payment.getVpa())
                .cardNetwork(payment.getCardNetwork())
                .cardLast4(payment.getCardLast4())
                .errorCode(payment.getErrorCode())
                .errorDescription(payment.getErrorDescription())
                // .createdAt(payment.getCreatedAt().toString()) // formatted
                // .updatedAt(payment.getUpdatedAt().toString()) 
                .build();
    }
}
