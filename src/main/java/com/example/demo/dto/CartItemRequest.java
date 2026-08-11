package com.example.demo.dto;

import com.example.demo.model.TaxType;
import lombok.Data;

@Data
public class CartItemRequest {
    private Long productId;
    private int quantity;
    private TaxType taxType; // Senden Sie "TAKE_AWAY" für 7% oder "FOR_HERE" für 19%
}