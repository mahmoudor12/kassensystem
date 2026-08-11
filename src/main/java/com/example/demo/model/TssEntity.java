package com.example.demo.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.Date;

@Entity
@Table(name = "tss")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class TssEntity {

    @Id
    private String id;

    private String tssId;     // Die echte Fiskaly UUID der TSS
    private String clientId;  // Die echte Fiskaly UUID des Clients
    private String state;
}


