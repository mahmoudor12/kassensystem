package com.example.demo.model;


import jakarta.persistence.*;
import lombok.Data;

@Entity @Data
public class TransactionItem {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String productName;
    private int quantity;
    private double unitNetPrice;
    @Enumerated(EnumType.STRING)
    private TaxType appliedTaxType;
    private double totalItemGross;
}