package com.example.demo.model;


import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;

@Entity @Data
public class Transaction {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private LocalDateTime timestamp;
    private double totalNet;
    private double totalTax;
    private double totalGross;
    private String paymentMethod; // "CASH", "CARD"
    private String tseSignature;  // مكان لحفظ توقيع TSE لاحقاً

    @OneToMany(cascade = CascadeType.ALL)
    private List<TransactionItem> items;
}