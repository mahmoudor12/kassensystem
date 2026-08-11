package com.example.demo.model;


import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.List;

@Entity
@NoArgsConstructor
@AllArgsConstructor
@Setter
@Getter

public class CustomerOrder {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long tableId;
    private LocalDateTime createdAt;
    @Enumerated(EnumType.STRING)
    private OrderStatus status; // NEW, COOKING, SERVED, PAYMENT_REQUESTED, PAID

    @OneToMany(cascade = CascadeType.ALL)
    private List<OrderItem> items;
}

