package com.gateway.services;

import org.springframework.stereotype.Service;
import java.util.regex.Pattern;

@Service
public class ValidationService {

    private static final Pattern VPA_PATTERN = Pattern.compile("^[a-zA-Z0-9._-]+@[a-zA-Z0-9]+$");

    public boolean validateVPA(String vpa) {
        if (vpa == null) return false;
        // Requirements:
        // Before @: One or more alphanumeric characters, dots, underscores, or hyphens
        // After @: One or more alphanumeric characters
        return VPA_PATTERN.matcher(vpa).matches();
    }

    public boolean validateLuhn(String cardNumber) {
        if (cardNumber == null) return false;
        String sanitized = cardNumber.replaceAll("[\\s-]", "");
        
        if (!sanitized.matches("\\d{13,19}")) {
            return false;
        }

        int sum = 0;
        boolean alternate = false;
        
        // Loop from right to left
        for (int i = sanitized.length() - 1; i >= 0; i--) {
            int n = Integer.parseInt(sanitized.substring(i, i + 1));
            
            if (alternate) {
                n *= 2;
                if (n > 9) {
                    n -= 9;
                }
            }
            sum += n;
            alternate = !alternate;
        }
        
        return (sum % 10 == 0);
    }

    public String detectCardNetwork(String cardNumber) {
        if (cardNumber == null) return "unknown";
        String sanitized = cardNumber.replaceAll("[\\s-]", "");
        
        if (sanitized.startsWith("4")) {
            return "visa";
        } else {
            // Check for 2-digit prefixes
            if (sanitized.length() >= 2) {
                int firstTwo = Integer.parseInt(sanitized.substring(0, 2));
                
                // Mastercard: 51-55
                if (firstTwo >= 51 && firstTwo <= 55) {
                    return "mastercard";
                }
                
                // Amex: 34, 37
                if (firstTwo == 34 || firstTwo == 37) {
                    return "amex";
                }
                
                // RuPay: 60, 65, 81-89
                if (firstTwo == 60 || firstTwo == 65 || (firstTwo >= 81 && firstTwo <= 89)) {
                    return "rupay";
                }
            }
        }
        
        return "unknown";
    }

    public boolean validateExpiry(String expiryMonth, String expiryYear) {
        try {
            int month = Integer.parseInt(expiryMonth);
            int year = Integer.parseInt(expiryYear);
            
            if (month < 1 || month > 12) return false;

            // Handle 2-digit year
            if (expiryYear.length() == 2) {
                year += 2000;
            }

            java.time.YearMonth expiry = java.time.YearMonth.of(year, month);
            java.time.YearMonth now = java.time.YearMonth.now();

            return !expiry.isBefore(now);
        } catch (NumberFormatException | java.time.DateTimeException e) {
            return false;
        }
    }
}
