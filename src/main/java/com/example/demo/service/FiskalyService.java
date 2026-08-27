package com.example.demo.service;


import com.example.demo.model.*;
import com.example.demo.repository.*;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class FiskalyService {

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final TssRepository tssRepository;

    @Value("${fiskaly.api-key}")
    private String apiKey;

    @Value("${fiskaly.api-secret}")
    private String apiSecret;

    @Value("${fiskaly.base-url}")
    private String baseUrl;

    private String accessToken;
    private String tssId;
    private String clientId;
    private final String adminPin = "123456";

    // 1. Authentifizierung und Token holen
    public String authenticate() throws Exception {
        String url = baseUrl + "/auth";
        Map<String, String> request = new HashMap<>();
        request.put("api_key", apiKey);
        request.put("api_secret", apiSecret);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<Map<String, String>> entity = new HttpEntity<>(request, headers);

        ResponseEntity<String> response = restTemplate.exchange(
                url, HttpMethod.POST, entity, String.class);

        JsonNode json = objectMapper.readTree(response.getBody());
        this.accessToken = json.get("access_token").asText();
        log.info("✅ Fiskaly Authenticated successfully");
        return accessToken;
    }

    private void createNewTss(String generatedTssId) throws Exception {
        String url = baseUrl + "/tss/" + generatedTssId;

        Map<String, String> request = Map.of(
                "description", "Cafe Kassensystem TSS"
        );

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(accessToken);
        headers.setContentType(MediaType.APPLICATION_JSON);

        HttpEntity<Map<String, String>> entity = new HttpEntity<>(request, headers);

        // Response abfangen, da hier der dynamische admin_puk drin steht!
        ResponseEntity<String> response = restTemplate.exchange(url, HttpMethod.PUT, entity, String.class);
        log.info("✔️ TSS created with ID: {}", generatedTssId);

        // WICHTIG: admin_puk aus der Antwort auslesen
        JsonNode jsonResponse = objectMapper.readTree(response.getBody());
        String adminPuk = jsonResponse.get("admin_puk").asText();

        // Richtige Reihenfolge für die Initialisierung
        updateTssState(generatedTssId, "UNINITIALIZED");
        setAdminPin(generatedTssId, adminPuk); // Dynamischen PUK übergeben
        authenticateAdmin(generatedTssId);
        updateTssState(generatedTssId, "INITIALIZED");
        registerClient(generatedTssId);
    }

    // Zentraler Einstiegspunkt zur TSS-Initialisierung (Prüft die DB)
    public void initializeTss() {
        try {
            if (accessToken == null) {
                authenticate();
            }

            // 1. Prüfen, ob bereits eine Haupt-TSS in der DB hinterlegt ist
            Optional<TssEntity> existing = tssRepository.findById("MAIN_TSS");

            if (existing.isPresent()) {
                TssEntity tssEntity = existing.get();
                this.tssId = tssEntity.getTssId();
                this.clientId = tssEntity.getClientId();
                log.info("✔️ Existing TSS loaded from DB: TSS-ID={}, Client-ID={}", tssId, clientId);
                return;
            }

            // 2. Wenn keine existiert, neue UUID erzeugen und bei Fiskaly registrieren
            this.tssId = UUID.randomUUID().toString();
            createNewTss(this.tssId);

            // 3. In DB speichern
            TssEntity tss = new TssEntity();
            tss.setId("MAIN_TSS");
            tss.setTssId(this.tssId);
            tss.setClientId(this.clientId);
            tss.setState("INITIALIZED");
            tssRepository.save(tss);

            log.info("✔️ New TSS created, initialized and saved to DB: {}", tssId);

        } catch (Exception e) {
            log.error("❌ Fehler bei TSS-Initialisierung: {}", e.getMessage());
            throw new RuntimeException("TSS-Initialisierung fehlgeschlagen", e);
        }
    }

    private void updateTssState(String targetTssId, String state) throws Exception {
        String url = baseUrl + "/tss/" + targetTssId;
        Map<String, Object> request = new HashMap<>();
        request.put("state", state);

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(accessToken);
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(request, headers);

        restTemplate.exchange(url, HttpMethod.PATCH, entity, String.class);
        log.info("✅ TSS state updated to: {}", state);
    }

    private void setAdminPin(String targetTssId, String adminPuk) throws Exception {
        String url = baseUrl + "/tss/" + targetTssId + "/admin";
        Map<String, String> request = new HashMap<>();
        request.put("admin_puk", adminPuk); // Dynamischen PUK nutzen
        request.put("new_admin_pin", adminPin);

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(accessToken);
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<Map<String, String>> entity = new HttpEntity<>(request, headers);

        restTemplate.exchange(url, HttpMethod.PATCH, entity, String.class);
        log.info("✅ Admin PIN set for TSS: {}", targetTssId);
    }

    private void authenticateAdmin(String targetTssId) throws Exception {
        String url = baseUrl + "/tss/" + targetTssId + "/admin/auth";
        Map<String, String> request = new HashMap<>();
        request.put("admin_pin", adminPin);

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(accessToken);
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<Map<String, String>> entity = new HttpEntity<>(request, headers);

        restTemplate.exchange(url, HttpMethod.POST, entity, String.class);
        log.info("✅ Admin authenticated for TSS: {}", targetTssId);
    }

    private void registerClient(String targetTssId) throws Exception {
        this.clientId = UUID.randomUUID().toString();
        String url = baseUrl + "/tss/" + targetTssId + "/client/" + clientId;

        Map<String, String> request = new HashMap<>();
        request.put("serial_number", "Kasse-01");

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(accessToken);
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<Map<String, String>> entity = new HttpEntity<>(request, headers);

        restTemplate.exchange(url, HttpMethod.PUT, entity, String.class);
        log.info("✅ Client registered with ID: {}", clientId);
    }

    // Transaktion signieren
    public FiskalyResult signTransaction(String transactionId, BigDecimal totalGross) throws Exception {
        if (accessToken == null) authenticate();
        if (tssId == null || clientId == null) {
            throw new IllegalStateException("TSS oder Client wurde nicht initialisiert!");
        }

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(accessToken);
        headers.setContentType(MediaType.APPLICATION_JSON);

        // 1. Transaktion starten (ACTIVE)
        String startUrl = baseUrl + "/tss/" + tssId + "/tx/" + transactionId + "?tx_revision=1";
        Map<String, Object> startRequest = new LinkedHashMap<>();
        startRequest.put("state", "ACTIVE");
        startRequest.put("client_id", clientId);
        HttpEntity<Map<String, Object>> startEntity = new HttpEntity<>(startRequest, headers);
        restTemplate.exchange(startUrl, HttpMethod.PUT, startEntity, String.class);

        // 2. Transaktion abschließen (FINISHED) – mit der korrekten Struktur
        Map<String, Object> finishRequest = new LinkedHashMap<>();
        finishRequest.put("state", "FINISHED");
        finishRequest.put("client_id", clientId);
        // Betrag auf 2 Dezimalstellen formatieren
        String formattedAmount = totalGross.setScale(2, java.math.RoundingMode.HALF_UP).toPlainString();

        // receipt-Objekt bauen
        Map<String, Object> receipt = new LinkedHashMap<>();
        receipt.put("receipt_type", "RECEIPT");

        // amounts_per_vat_rate
        List<Map<String, Object>> vatRates = new ArrayList<>();
        Map<String, Object> vatRate = new LinkedHashMap<>();
        vatRate.put("vat_rate", "NORMAL");
        vatRate.put("amount", formattedAmount); // String!
        vatRates.add(vatRate);
        receipt.put("amounts_per_vat_rate", vatRates);

        // amounts_per_payment_type
        List<Map<String, Object>> paymentTypes = new ArrayList<>();
        Map<String, Object> payment = new LinkedHashMap<>();
        payment.put("payment_type", "CASH");
        payment.put("amount", formattedAmount); // String!
        paymentTypes.add(payment);
        receipt.put("amounts_per_payment_type", paymentTypes);

        // schema.standard_v1.receipt
        Map<String, Object> standardV1 = new LinkedHashMap<>();
        standardV1.put("receipt", receipt);
        Map<String, Object> schema = new LinkedHashMap<>();
        schema.put("standard_v1", standardV1);
        finishRequest.put("schema", schema);

        // JSON serialisieren und loggen
        String requestJson = objectMapper.writeValueAsString(finishRequest);
        log.info("📤 Sending finish request JSON: {}", requestJson);

        HttpEntity<String> finishEntity = new HttpEntity<>(requestJson, headers);
        String finishUrl = baseUrl + "/tss/" + tssId + "/tx/" + transactionId + "?tx_revision=2";
        ResponseEntity<String> response = restTemplate.exchange(
                finishUrl, HttpMethod.PUT, finishEntity, String.class);

        JsonNode json = objectMapper.readTree(response.getBody());
        String signature = json.path("signature").path("value").asText();
        // ⭐ NEU: Die lückenlose Transaktionsnummer von Fiskaly auslesen
        int transactionNumber = json.path("transaction_number").asInt();
        log.info("✅ Transaction signed: {}", signature);

        return new FiskalyResult(signature,transactionNumber);
    }

    public record FiskalyResult(String signature, int transactionNumber) {}
}