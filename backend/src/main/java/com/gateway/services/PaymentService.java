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
    private JobQueueService jobQueueService;

    private static final String CHARACTERS = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz";
    private static final SecureRandom RANDOM = new SecureRandom();

    public Dtos.PaymentResponse processPayment(Order order, Dtos.PaymentRequest request) {
        // Create initial payment record
        Payment payment = new Payment();
        payment.setId(generatePaymentId());
        payment.setOrderId(order.getId());
        payment.setMerchantId(order.getMerchantId());
        payment.setAmount(order.getAmount());
        payment.setCurrency(order.getCurrency());
        payment.setMethod(request.getMethod());
        payment.setStatus("pending"); // Async processing status

        if ("upi".equals(request.getMethod())) {
            payment.setVpa(request.getVpa());
        } else if ("card".equals(request.getMethod())) {
            payment.setCardNetwork(validationService.detectCardNetwork(request.getCard().getNumber()));
            String num = request.getCard().getNumber().replaceAll("[\\s-]", "");
            payment.setCardLast4(num.substring(num.length() - 4));
        }

        payment = paymentRepository.save(payment);

        // Enqueue Job
        jobQueueService.enqueuePayment(payment.getId());

        return Dtos.toPaymentResponse(payment);
    }

    public Payment getPayment(String id) {
        return paymentRepository.findById(id).orElse(null);
    }

    public java.util.List<Payment> getPayments(java.util.UUID merchantId) {
        return paymentRepository.findByMerchantId(merchantId);
    }

    public Payment capturePayment(String paymentId) {
        Payment payment = getPayment(paymentId);
        if (payment != null) {
            payment.setCaptured(true);
            return paymentRepository.save(payment);
        }
        return null;
    }

    private String generatePaymentId() {
        StringBuilder sb = new StringBuilder("pay_");
        for (int i = 0; i < 16; i++) {
            sb.append(CHARACTERS.charAt(RANDOM.nextInt(CHARACTERS.length())));
        }
        return sb.toString();
    }
}
