package com.example.demo.model;


import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Customer {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String firstName;
    private String lastName;
    private String email;
    private String phone;
    private String address;

    private LocalDate birthDate;
    private String notes;
    private Double TotalSpent = 0.0;
    private Integer loyaltyPoints = 0;
    private LocalDateTime lastVisit;
    private LocalDateTime createdAt = LocalDateTime.now();
}