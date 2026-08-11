package com.example.demo.model;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Entity
@Setter
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "transactions")
public class Transaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private LocalDateTime timestamp;

    // WICHTIG: Wieder BigDecimal statt double für präzise Finanzberechnungen
    private BigDecimal totalNet;
    private BigDecimal totalTax;
    private BigDecimal totalGross;

    private String paymentMethod; // Z. B. "CASH", "CARD"

    // Kommentar ins Deutsche übersetzt (TSE = Technische Sicherheitseinrichtung für Kassen)
    private String tseSignature;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "transaction_id") // Erstellt eine saubere Fremdschlüssel-Spalte in der Artikel-Tabelle
    private List<TransactionItem> items;
}