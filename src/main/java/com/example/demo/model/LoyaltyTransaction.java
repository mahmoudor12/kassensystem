package com.example.demo.model;


import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class LoyaltyTransaction {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long customerId;
    private int pointsChanged;
    private String reason; // "EARNED_FROM_PURCHASE", "REDEEMED_FOR_DISCOUNT", "BONUS_BIRTHDAY"
    private LocalDateTime timestamp = LocalDateTime.now();
    private Long transactionId;
    private BigDecimal transactionAmount;
}