package com.example.demo.dto;



import lombok.Data;
import lombok.Getter;

@Data
public class FinalizeRequest {
    private CartRequest cartRequest;
    private String paymentMethod; // "CASH" أو "CARD"

    private String customerEmail;
    private boolean isUseLoyaltyPoints;
}