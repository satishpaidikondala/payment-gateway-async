


package com.gateway.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.gateway.dto.Dtos;
import com.gateway.models.Merchant;
import com.gateway.repositories.MerchantRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Optional;

@Component
public class AuthenticationFilter extends OncePerRequestFilter {

    @Autowired
    private MerchantRepository merchantRepository;

    @Autowired
    private ObjectMapper objectMapper;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        String path = request.getRequestURI();

        // 1. SKIP PUBLIC ENDPOINTS
        if (isPublicEndpoint(path, request.getMethod())) {
            filterChain.doFilter(request, response);
            return;
        }

        // 2. CHECK HEADERS
        String apiKey = request.getHeader("X-Api-Key");
        String apiSecret = request.getHeader("X-Api-Secret");

        if (apiKey == null || apiSecret == null) {
            sendError(response, "AUTHENTICATION_ERROR", "Invalid API credentials");
            return;
        }

        // 3. VALIDATE CREDENTIALS
        Optional<Merchant> merchantOpt = merchantRepository.findByApiKey(apiKey);
        if (merchantOpt.isEmpty() || !merchantOpt.get().getApiSecret().equals(apiSecret)) {
            sendError(response, "AUTHENTICATION_ERROR", "Invalid API credentials");
            return;
        }

        // 4. SET CONTEXT AND PROCEED
        request.setAttribute("merchant", merchantOpt.get());
        filterChain.doFilter(request, response);
    }

    private boolean isPublicEndpoint(String path, String method) {
        // Health check -> Public
        if (path.equals("/health")) return true;
        
        // Test endpoints -> Public
        if (path.startsWith("/api/v1/test")) return true;

        // Checkout page endpoints
        // 1. Get Public Order Details
        if (path.matches("/api/v1/orders/([^/]+)/public") && "GET".equalsIgnoreCase(method)) return true;
        
        // 2. Create Payment (Public)
        if (path.equals("/api/v1/payments") && "POST".equalsIgnoreCase(method)) return true;
        
        // 3. Poll Payment Status (Public)
        if (path.matches("/api/v1/payments/([^/]+)") && "GET".equalsIgnoreCase(method)) return true;
        
        // 4. Preflight Requests (CORS)
        if ("OPTIONS".equalsIgnoreCase(method)) return true;
        
        return false;
    }

    private void sendError(HttpServletResponse response, String code, String description) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json");
        
        Dtos.ErrorResponse errorResponse = Dtos.ErrorResponse.builder()
            .error(Dtos.ErrorResponse.ErrorDetail.builder()
                .code(code)
                .description(description)
                .build())
            .build();
            
        response.getWriter().write(objectMapper.writeValueAsString(errorResponse));
    }
}
