package com.example.demo.dto;



import lombok.Data;

@Data
public class FinalizeRequest {
    private CartRequest cartRequest;
    private String paymentMethod; // "CASH" أو "CARD"
}