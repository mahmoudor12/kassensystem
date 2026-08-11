package com.example.demo.dto;


import lombok.Data;
import java.util.List;

@Data
public class CustomerOrderRequest {
    private Long tableId;
    private List<CustomerOrderItemRequest> items;
}