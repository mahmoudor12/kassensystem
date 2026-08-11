package com.example.demo.dto;


import lombok.Data;
import java.util.List;

@Data
public class CartRequest {
    private List<CartItemRequest> items;
}