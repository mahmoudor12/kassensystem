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
    private int tseTransactionNumber;
    private String paymentMethod; // Z. B. "CASH", "CARD"
    private String tseTransactionId; // ← Neu!
    // Kommentar ins Deutsche übersetzt (TSE = Technische Sicherheitseinrichtung für Kassen)
    private String tseSignature;

    @OneToMany(cascade = CascadeType.ALL, fetch = FetchType.EAGER)
    @JoinColumn(name = "transaction_id")
    private List<TransactionItem> items;
}