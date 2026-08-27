package com.example.demo.controller;

import com.example.demo.model.Transaction;
import com.example.demo.repository.TransactionRepository;
import com.example.demo.service.FiskalyService;
import com.example.demo.service.ReceiptPrinterService;
import com.example.demo.service.TransactionService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@Slf4j
public class WebhookController {

    private final TransactionRepository transactionRepository;
    private final FiskalyService fiskalyService;
    private final ReceiptPrinterService receiptPrinterService;

    /**
     * Empfängt den Webhook von SumUp nach einer erfolgreichen Zahlung.
     */
    @PostMapping("/api/webhooks/sumup")
    public ResponseEntity<?> handleSumUpWebhook(
            @RequestBody String payload,
            @RequestHeader(value = "Sumup-Signature", required = false) String signature) {

        try {
            log.info("📥 SumUp Webhook empfangen: {}", payload);

            ObjectMapper mapper = new ObjectMapper();
            JsonNode json = mapper.readTree(payload);

            // Event-Typ prüfen
            String eventType = json.path("event_type").asText();
            if (!"checkout.paid".equals(eventType)) {
                log.info("ℹ️ Webhook ignoriert (Event: {})", eventType);
                return ResponseEntity.ok("Ignored");
            }

            // Checkout-ID auslesen
            String checkoutId = json.path("checkout_id").asText();
            double amount = json.path("amount").asDouble();

            log.info("💰 Zahlung erhalten: Checkout {}, Betrag {} €", checkoutId, amount);

            // ⭐ Hier eine neue Transaktion speichern
            Transaction transaction = new Transaction();
            transaction.setTimestamp(LocalDateTime.now());
            transaction.setPaymentMethod("CARD");
            transaction.setTotalGross(BigDecimal.valueOf(amount));
            transaction.setTotalNet(BigDecimal.valueOf(amount / 1.19));
            transaction.setTotalTax(BigDecimal.valueOf(amount - (amount / 1.19)));

            // TSE-Signierung (falls erforderlich)
            String txId = UUID.randomUUID().toString();
            // FiskalyService muss hier aufgerufen werden
            // FiskalyResult result = fiskalyService.signTransaction(txId, transaction.getTotalGross());
            // transaction.setTseSignature(result.signature());
            // transaction.setTseTransactionNumber(result.transactionNumber());
            // transaction.setTseTransactionId(txId);

            Transaction saved = transactionRepository.save(transaction);

            log.info("✅ Transaktion {} gespeichert", saved.getId());

            return ResponseEntity.ok(Map.of("status", "success"));

        } catch (Exception e) {
            log.error("❌ Fehler beim Verarbeiten des Webhooks: {}", e.getMessage());
            return ResponseEntity.internalServerError().body(Map.of("error", e.getMessage()));
        }
    }
}