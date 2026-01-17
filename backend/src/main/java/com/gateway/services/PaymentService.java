package com.gateway.services;

import com.gateway.dto.Dtos;
import com.gateway.models.Order;
import com.gateway.models.Payment;
import com.gateway.repositories.PaymentRepository;
import com.gateway.repositories.OrderRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.util.Map;

@Service
public class PaymentService {

    @Autowired
    private PaymentRepository paymentRepository;
    
    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private ValidationService validationService;

    @Autowired
    private WebhookService webhookService;

    @Value("${TEST_MODE:false}")
    private boolean testMode;

    @Value("${TEST_PAYMENT_SUCCESS:true}")
    private boolean testPaymentSuccess;

    @Value("${TEST_PROCESSING_DELAY:1000}")
    private long testProcessingDelay;

    @Value("${UPI_SUCCESS_RATE:0.90}")
    private double upiSuccessRate;

    @Value("${CARD_SUCCESS_RATE:0.95}")
    private double cardSuccessRate;

    private static final String CHARACTERS = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz";
    private static final SecureRandom RANDOM = new SecureRandom();

    public Dtos.PaymentResponse processPayment(Order order, Dtos.PaymentRequest request) throws InterruptedException {
        // Create initial payment record
        Payment payment = new Payment();
        payment.setId(generatePaymentId());
        payment.setOrderId(order.getId());
        payment.setMerchantId(order.getMerchantId());
        payment.setAmount(order.getAmount());
        payment.setCurrency(order.getCurrency());
        payment.setMethod(request.getMethod());
        payment.setStatus("processing"); // Immediate processing status

        if ("upi".equals(request.getMethod())) {
            payment.setVpa(request.getVpa());
        } else if ("card".equals(request.getMethod())) {
            payment.setCardNetwork(validationService.detectCardNetwork(request.getCard().getNumber()));
            String num = request.getCard().getNumber().replaceAll("[\\s-]", "");
            payment.setCardLast4(num.substring(num.length() - 4));
        }

        payment = paymentRepository.save(payment);

        // Simulation Delay
        simulateProcessing();

        // Determine Outcome
        boolean success = determineSuccess(request.getMethod());
        
        if (success) {
            payment.setStatus("success");
            // Also update order status? Requirement doesn't explicitly say so but it's good practice.
        } else {
            payment.setStatus("failed");
            payment.setErrorCode("PAYMENT_FAILED");
            payment.setErrorDescription("The payment could not be processed.");
        }

        payment = paymentRepository.save(payment);
        
        // Trigger Webhook
        try {
             webhookService.triggerWebhook(payment);
        } catch (Exception e) {
            System.err.println("Webhook trigger failed: " + e.getMessage());
        }

        return Dtos.toPaymentResponse(payment);
    }
    
    public Payment getPayment(String id) {
        return paymentRepository.findById(id).orElse(null);
    }

    public java.util.List<Payment> getPayments(java.util.UUID merchantId) {
        return paymentRepository.findByMerchantId(merchantId);
    }

    private void simulateProcessing() throws InterruptedException {
        if (testMode) {
            Thread.sleep(testProcessingDelay);
        } else {
            // Random delay 5-10s
            long delay = 5000 + RANDOM.nextInt(5000);
            Thread.sleep(delay);
        }
    }

    private boolean determineSuccess(String method) {
        if (testMode) {
            return testPaymentSuccess;
        }
        
        double roll = RANDOM.nextDouble();
        if ("upi".equals(method)) {
            return roll < upiSuccessRate;
        } else {
            return roll < cardSuccessRate;
        }
    }

    private String generatePaymentId() {
        StringBuilder sb = new StringBuilder("pay_");
        for (int i = 0; i < 16; i++) {
            sb.append(CHARACTERS.charAt(RANDOM.nextInt(CHARACTERS.length())));
        }
        return sb.toString();
    }
}
