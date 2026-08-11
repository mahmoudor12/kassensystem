package com.example.demo.dto;

import com.example.demo.model.TaxType;
import lombok.Data;

@Data
public class CustomerOrderItemRequest {
    private Long productId;
    private int quantity;
    private TaxType taxType; // FOR_HERE (19%) أو TAKE_AWAY (7%)
}