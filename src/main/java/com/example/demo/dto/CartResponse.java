package com.example.demo.dto;


import lombok.AllArgsConstructor;
import lombok.Data;

import java.math.BigDecimal;

@Data @AllArgsConstructor
public class CartResponse {
    private BigDecimal totalNet;
    private BigDecimal totalTax;
    private BigDecimal totalGross;
}