package com.example.demo.model;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;

@Entity
@Setter
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "transaction_item") // Konvention: Snake_case für Datenbank-Tabellennamen
public class TransactionItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String productName;

    private int quantity;

    // WICHTIG: Für Preise und Geldbeträge sollte niemals 'double' verwendet werden,
    // da dies zu ungenauen Rundungsfehlern führt. BigDecimal ist hier Pflicht.
    private BigDecimal unitNetPrice;

    @Enumerated(EnumType.STRING)
    private TaxType appliedTaxType;

    private BigDecimal totalItemGross;
}