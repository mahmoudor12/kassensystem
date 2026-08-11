package com.example.demo.dto;



import lombok.AllArgsConstructor;
import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;

@Data
@AllArgsConstructor
public class ReceiptDto {
    private String storeName;          // Name des Cafés
    private LocalDateTime timestamp;
    private String transactionId;
    private List<String> itemLines;    // Artikelzeilen (Name + Anzahl + Preis)
    private String totalNet;
    private String totalTax;
    private String totalGross;
    private String paymentMethod;
    private String tseSignature;       // Rechtliche Signatur (TSE)
    private String qrCodeData;         // Optional: QR-Code-Daten für die TSE-Prüfung
}