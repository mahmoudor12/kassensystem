package com.example.demo.controller;

import com.example.demo.dto.CustomerOrderRequest;
import com.example.demo.dto.LoyaltyStatsDTO;
import com.example.demo.dto.ReceiptDto;
import com.example.demo.model.*;
import com.example.demo.repository.CustomerRepository;
import com.example.demo.repository.ProductRepository;
import com.example.demo.service.CustomerOrderService;
import com.example.demo.service.CustomerService;
import com.example.demo.service.TransactionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Slf4j
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class CustomerController {

    private final ProductRepository productRepository;
    private final CustomerOrderService customerOrderService;
    private final TransactionService transactionService;
    private final CustomerRepository customerRepository;
    private final CustomerService customerService; // neu hinzugefügt

    // ----- Kundenschnittstellen (Customer) -----

    // 1. Produktliste für den Kunden abrufen
    @GetMapping("/customer/menu")
    public List<Product> getMenu() {
        return productRepository.findAll();
    }

    // 2. Kunde anlegen (vom Frontend verwendet)
    @PostMapping("/create")
    public ResponseEntity<?> createCustomer(@RequestBody Customer customer) {
        try {
            if (customer.getEmail() != null && !customer.getEmail().isBlank()) {
                Optional<Customer> existing = customerRepository.findByEmail(customer.getEmail());
                if (existing.isPresent()) {
                    return ResponseEntity.badRequest().body(Map.of("error", "Ein Kunde mit dieser E‑Mail existiert bereits."));
                }
            }
            customer.setLoyaltyPoints(0);
            customer.setTotalSpent(0.0);
            customer.setCreatedAt(LocalDateTime.now());
            customer.setLastVisit(null);
            Customer saved = customerRepository.save(customer);
            return ResponseEntity.ok(saved);
        } catch (Exception e) {
            log.error("Fehler beim Anlegen des Kunden: {}", e.getMessage());
            return ResponseEntity.internalServerError().body(Map.of("error", "Kunde konnte nicht angelegt werden."));
        }
    }

    // 3. Kunde gibt eine neue Bestellung auf
    @PostMapping("/customer/order")
    public CustomerOrder createOrder(@RequestBody CustomerOrderRequest request) {
        return customerOrderService.createNewOrder(request);
    }
    @GetMapping("/owner/orders")
    public List<CustomerOrder> createOrder() {
        return customerOrderService.findAll();
    }

    // 4. Kunde fordert die Zahlung an (Benachrichtigung für den Inhaber)
    @PostMapping("/customer/request-payment/{orderId}")
    public String requestPayment(@PathVariable Long orderId) {
        customerOrderService.requestPayment(orderId);
        return "Payment request sent to owner.";
    }

    // ----- Inhaberschnittstellen (Owner) -----

    // 5. Alle Bestellungen abrufen, die bezahlt werden möchten
    @GetMapping("/owner/payment-requests")
    public List<CustomerOrder> getPaymentRequests() {
        return customerOrderService.getOrdersByStatus(OrderStatus.PAYMENT_REQUESTED);
    }

    // 6. Inhaber schließt die Rechnung ab und signiert sie (Verknüpfung mit dem Kassensystem)
    @PostMapping("/owner/settle/{orderId}")
    public ReceiptDto settleOrder(@PathVariable Long orderId,
                                  @RequestParam(defaultValue = "CASH") String paymentMethod) throws Exception {
        return transactionService.settleCustomerOrder(orderId, paymentMethod);
    }

    // ----- Kundenverwaltung (Customer Management) -----

    // 7. Sucht nach Kunden (mit Unterstützung für Teil- oder Volltextsuche)
    @GetMapping("/customers/search")
    public List<Customer> searchCustomers(@RequestParam(required = false) String query) {
        return customerService.searchCustomers(query);
    }

    // 8. Ruft einen bestimmten Kunden anhand seiner E-Mail-Adresse ab
    @GetMapping("/customers/by-email")
    public Customer getCustomerByEmail(@RequestParam String email) {
        return customerService.getCustomerByEmail(email);
    }

    // 9. Ruft die Transaktions- und Punktehistorie für einen spezifischen Kunden ab
    @GetMapping("/customers/{customerId}/loyalty-history")
    public List<LoyaltyTransaction> getLoyaltyHistory(@PathVariable Long customerId) {
        return customerService.getCustomerLoyaltyHistory(customerId);
    }

    // 10. Ruft allgemeine Statistiken des Treueprogramms ab (für das Berichte-Dashboard)
    @GetMapping("/customers/loyalty-stats")
    public LoyaltyStatsDTO getLoyaltyStats() {
        return customerService.getLoyaltyStats();
    }
}