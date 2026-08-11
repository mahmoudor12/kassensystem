package com.example.demo.model;



import jakarta.persistence.*;
import lombok.*;

@Entity
@NoArgsConstructor
@AllArgsConstructor
@Setter
@Getter

public class CafeTable {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private int tableNumber;
    private String qrCodeUrl;
    private boolean isOccupied;
}