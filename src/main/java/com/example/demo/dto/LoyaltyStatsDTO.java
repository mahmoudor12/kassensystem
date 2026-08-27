package com.example.demo.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor

public class LoyaltyStatsDTO {
    private long totalCustomers;
    private long totalPoints;
    private String topCustomer;
}