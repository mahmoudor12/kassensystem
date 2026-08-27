package com.example.demo.service;

import com.example.demo.dto.LoyaltyStatsDTO;
import com.example.demo.model.Customer;
import com.example.demo.model.LoyaltyTransaction;
import com.example.demo.repository.CustomerRepository;
import com.example.demo.repository.LoyaltyTransactionReporsitory;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CustomerService {

    private final CustomerRepository customerRepository;
    private final LoyaltyTransactionReporsitory loyaltyTransactionRepository;

    /**
     * Sucht nach Kunden anhand eines Suchbegriffs (Name, E-Mail etc.).
     * Wenn der Suchbegriff leer ist, werden alle Kunden zurückgegeben.
     */
    public List<Customer> searchCustomers(String query) {
        if (query == null || query.isBlank()) {
            return customerRepository.findAll();
        }
        return customerRepository.searchCustomers(query);
    }

    /**
     * Ruft den Treuepunkte-Verlauf (Transaktionshistorie) für einen bestimmten Kunden ab,
     * sortiert nach dem Zeitstempel absteigend (neueste zuerst).
     */
    public List<LoyaltyTransaction> getCustomerLoyaltyHistory(Long customerId) {
        return loyaltyTransactionRepository.findByCustomerIdOrderByTimestampDesc(customerId);
    }

    /**
     * Ermittelt allgemeine Statistiken zum Treueprogramm (Gesamtanzahl Kunden,
     * Summe aller Punkte und den treuesten Kunden).
     */
    public LoyaltyStatsDTO getLoyaltyStats() {
        long totalCustomers = customerRepository.countTotalCustomers();
        Long totalPoints = customerRepository.sumTotalPoints();
        Customer topCustomer = customerRepository.findTopCustomerByPoints();

        return new LoyaltyStatsDTO(
                totalCustomers,
                totalPoints != null ? totalPoints : 0L,
                topCustomer != null ? topCustomer.getFirstName() + " " + topCustomer.getLastName() : "Kein Kunde"
        );
    }

    /**
     * Findet und gibt einen Kunden anhand seiner E-Mail-Adresse zurück.
     * Gibt null zurück, falls kein Kunde gefunden wird.
     */
    public Customer getCustomerByEmail(String email) {
        return customerRepository.findByEmail(email).orElse(null);
    }
    public Customer createCustomer(Customer customer) {
        // E‑Mail auf Eindeutigkeit prüfen (falls vorhanden)
        if (customer.getEmail() != null && !customer.getEmail().isBlank()) {
            if (customerRepository.findByEmail(customer.getEmail()).isPresent()) {
                throw new IllegalArgumentException("E‑Mail bereits vergeben.");
            }
        }
        customer.setLoyaltyPoints(0);
        customer.setTotalSpent(0.0);
        customer.setCreatedAt(LocalDateTime.now());
        return customerRepository.save(customer);
    }
}