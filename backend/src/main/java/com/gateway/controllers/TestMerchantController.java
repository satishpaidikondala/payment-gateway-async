package com.gateway.controllers;

import com.gateway.models.Merchant;
import com.gateway.repositories.MerchantRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/v1/test")
public class TestMerchantController {

    @Autowired
    private MerchantRepository merchantRepository;

    @GetMapping("/merchant")
    public ResponseEntity<?> getTestMerchant() {
        // "key_test_abc123" is the hardcoded known test key
        Optional<Merchant> merchantOpt = merchantRepository.findByApiKey("key_test_abc123");
        
        if (merchantOpt.isPresent()) {
            Merchant m = merchantOpt.get();
            Map<String, Object> response = new HashMap<>();
            response.put("id", m.getId());
            response.put("email", m.getEmail());
            response.put("api_key", m.getApiKey());
            response.put("seeded", true);
            return ResponseEntity.ok(response);
        } else {
            return ResponseEntity.notFound().build();
        }
    }
}
