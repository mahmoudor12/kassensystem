package com.example.demo.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class SumUpService {

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Value("${sumup.api-key}")
    private String apiKey;

    @Value("${sumup.merchant-code}")
    private String merchantCode;

    @Value("${sumup.sandbox:true}")
    private boolean sandbox;

    private String baseUrl = "https://api.sumup.com/v0.1";

    /**
     * Erstellt einen Checkout bei SumUp und gibt die Checkout-ID zurück.
     */
    public String createCheckout(double amount, String currency) throws Exception {
        String url = baseUrl + "/checkouts";

        // 1. Headers
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(apiKey);

        // 2. Request-Body
        Map<String, Object> request = new HashMap<>();
        request.put("amount", amount);
        request.put("currency", currency);
        request.put("checkout_reference", "TX-" + UUID.randomUUID().toString().substring(0, 8));
        request.put("merchant_code", merchantCode);
        request.put("description", "Kassensystem Zahlung");

        // 3. Optional: Sandbox-Modus aktivieren
        if (sandbox) {
            request.put("sandbox", true);
        }

        // 4. Senden
        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(request, headers);
        ResponseEntity<String> response = restTemplate.exchange(
                url, HttpMethod.POST, entity, String.class
        );

        // 5. Checkout-ID auslesen
        JsonNode json = objectMapper.readTree(response.getBody());
        String checkoutId = json.get("id").asText();
        log.info("✅ SumUp Checkout created: {}", checkoutId);
        return checkoutId;
    }

    /**
     * Prüft den Status eines Checkouts.
     */
    public String getCheckoutStatus(String checkoutId) throws Exception {
        String url = baseUrl + "/checkouts/" + checkoutId;

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(apiKey);

        HttpEntity<Void> entity = new HttpEntity<>(headers);
        ResponseEntity<String> response = restTemplate.exchange(
                url, HttpMethod.GET, entity, String.class
        );

        JsonNode json = objectMapper.readTree(response.getBody());
        return json.path("status").asText();
    }
}