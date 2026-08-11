package com.example.demo.service;


import com.example.demo.dto.ReceiptDto;
import com.example.demo.model.*;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Service
public class ReceiptPrinterService {

    private static final String STORE_NAME = "Mein Café Berlin";
    private static final String STORE_ADDRESS = "Hauptstr. 10, 10115 Berlin";
    private static final String STORE_TAX_ID = "DE123456789";

    public ReceiptDto generateReceipt(Transaction transaction) {
        List<String> lines = new ArrayList<>();

        // Header (Kopfbereich des Belegs)
        lines.add("=================================");
        lines.add("         " + STORE_NAME);
        lines.add("         " + STORE_ADDRESS);
        lines.add("         USt-IdNr: " + STORE_TAX_ID);
        lines.add("---------------------------------");
        lines.add("Datum: " + transaction.getTimestamp()
                .format(DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss")));
        lines.add("Beleg-Nr: " + transaction.getId());
        lines.add("---------------------------------");

        // Artikelzeilen
        for (TransactionItem item : transaction.getItems()) {
            String taxLabel = (item.getAppliedTaxType() == TaxType.TAKE_AWAY) ? "7% MwSt" : "19% MwSt";

            // Korrektur: Verwendung von BigDecimal für präzise Bruttopreisberechnung pro Einheit
            BigDecimal unitRate = getRate(item.getAppliedTaxType());
            BigDecimal unitGross = item.getUnitNetPrice().multiply(BigDecimal.ONE.add(unitRate))
                    .setScale(2, RoundingMode.HALF_UP);

            String productName = item.getProductName();
            String truncatedName = productName.length() > 20 ? productName.substring(0, 20) : productName;

            String line = String.format("%-20s %3d x %8.2s €  (%s)",
                    truncatedName,
                    item.getQuantity(),
                    unitGross.toString(),
                    taxLabel);
            lines.add(line);
        }

        lines.add("---------------------------------");
        lines.add(String.format("Netto:          %10.2s €", transaction.getTotalNet()));
        lines.add(String.format("MwSt (7/19%):   %10.2s €", transaction.getTotalTax()));
        lines.add("---------------------------------");
        lines.add(String.format("GESAMT:         %10.2s €", transaction.getTotalGross()));
        lines.add("---------------------------------");
        lines.add("Zahlung: " + transaction.getPaymentMethod());
        lines.add("---------------------------------");

        // TSE-Signatur (gekürzt für den Ausdruck)
        if (transaction.getTseSignature() != null) {
            String sig = transaction.getTseSignature().length() > 30 ?
                    transaction.getTseSignature().substring(0, 30) + "..." :
                    transaction.getTseSignature();
            lines.add("TSE-Sig: " + sig);
        }
        lines.add("=================================");
        lines.add("   Vielen Dank für Ihren Einkauf!");
        lines.add("   Bitte bewahren Sie den Beleg auf.");
        lines.add("=================================");

        return new ReceiptDto(
                STORE_NAME,
                transaction.getTimestamp(),
                String.valueOf(transaction.getId()),
                lines,
                transaction.getTotalNet().toString(),
                transaction.getTotalTax().toString(),
                transaction.getTotalGross().toString(),
                transaction.getPaymentMethod(),
                transaction.getTseSignature(),
                null
        );
    }

    private BigDecimal getRate(TaxType type) {
        return type == TaxType.TAKE_AWAY ? new BigDecimal("0.07") : new BigDecimal("0.19");
    }
}