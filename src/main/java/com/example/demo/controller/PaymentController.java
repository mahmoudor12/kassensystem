package com.example.demo.controller;

import com.example.demo.service.SumUpService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/payment")
@RequiredArgsConstructor
@Slf4j
public class PaymentController {

    private final SumUpService sumUpService;

    /**
     * Erstellt einen Checkout und gibt die Checkout-ID zurück.
     * Wird vom Frontend aufgerufen, bevor der Kunde die Karte hält.
     */
    @PostMapping("/create-checkout")
    public ResponseEntity<?> createCheckout(@RequestBody Map<String, Object> payload) {
        try {
            double amount = Double.parseDouble(payload.get("amount").toString());
            String currency = payload.getOrDefault("currency", "EUR").toString();

            String checkoutId = sumUpService.createCheckout(amount, currency);

            return ResponseEntity.ok(Map.of(
                    "checkoutId", checkoutId,
                    "amount", amount,
                    "currency", currency
            ));
        } catch (Exception e) {
            log.error("❌ Fehler beim Erstellen des Checkouts: {}", e.getMessage());
            return ResponseEntity.internalServerError().body(Map.of("error", "Checkout konnte nicht erstellt werden."));
        }
    }
}