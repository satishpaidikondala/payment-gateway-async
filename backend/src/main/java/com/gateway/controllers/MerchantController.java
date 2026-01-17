package com.gateway.controllers;

import com.gateway.models.Merchant;
import com.gateway.repositories.MerchantRepository;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.security.SecureRandom;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/merchants")
@RequiredArgsConstructor
public class MerchantController {

    private final MerchantRepository merchantRepository;
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final String CHARACTERS = "0123456789abcdefghijklmnopqrstuvwxyz";

    @GetMapping("/me")
    public ResponseEntity<?> getMe(HttpServletRequest httpRequest) {
        Merchant merchant = (Merchant) httpRequest.getAttribute("merchant");
        if (merchant == null) return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Authentication required");
        return ResponseEntity.ok(merchant);
    }

    @PutMapping("/me")
    public ResponseEntity<?> updateMe(
            HttpServletRequest httpRequest,
            @RequestBody Map<String, Object> body) {
        
        Merchant merchant = (Merchant) httpRequest.getAttribute("merchant");
        if (merchant == null) return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Authentication required");

        if (body.containsKey("webhook_url")) {
            merchant.setWebhookUrl((String) body.get("webhook_url"));
        }
        
        merchant = merchantRepository.save(merchant);
        return ResponseEntity.ok(merchant);
    }
    
    @PostMapping("/me/webhook-secret")
    public ResponseEntity<?> regenerateSecret(HttpServletRequest httpRequest) {
        Merchant merchant = (Merchant) httpRequest.getAttribute("merchant");
        if (merchant == null) return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Authentication required");

        StringBuilder sb = new StringBuilder("whsec_");
        for (int i = 0; i < 24; i++) {
            sb.append(CHARACTERS.charAt(RANDOM.nextInt(CHARACTERS.length())));
        }
        merchant.setWebhookSecret(sb.toString());
        merchant = merchantRepository.save(merchant);
        return ResponseEntity.ok(merchant);
    }
}
