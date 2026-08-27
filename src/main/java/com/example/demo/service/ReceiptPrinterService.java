package com.example.demo.service;

import com.example.demo.dto.ReceiptDto;
import com.example.demo.model.TaxType;
import com.example.demo.model.Transaction;
import com.example.demo.model.TransactionItem;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Service
@Slf4j
public class ReceiptPrinterService {

    private static final String STORE_NAME = "Mein Café Berlin";
    private static final String STORE_ADDRESS = "Hauptstr. 10, 10115 Berlin";
    private static final String STORE_TAX_ID = "DE123456789";
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss");

    public ReceiptDto generateReceipt(Transaction transaction) {
        List<String> lines = new ArrayList<>();

        // ─── Header ──────────────────────────────────────────────────────────
        lines.add("=================================");
        lines.add("         " + STORE_NAME);
        lines.add("         " + STORE_ADDRESS);
        lines.add("         USt-IdNr: " + STORE_TAX_ID);
        lines.add("---------------------------------");

        // Datum sicher formatieren
        LocalDateTime timestamp = transaction.getTimestamp();
        String dateStr = (timestamp != null)
                ? timestamp.format(DATE_FORMATTER)
                : "Unbekannt";
        lines.add("Datum: " + dateStr);

        // Beleg-Nummer (Fallback, falls noch nicht gesetzt)
        int tseNumber = transaction.getTseTransactionNumber();
        lines.add("Beleg-Nr: " + (tseNumber > 0 ? String.valueOf(tseNumber) : "-"));
        lines.add("---------------------------------");

        // ─── Artikelzeilen ──────────────────────────────────────────────────
        List<TransactionItem> items = transaction.getItems();
        if (items != null && !items.isEmpty()) {
            log.info("📦 Generiere Beleg mit {} Artikeln", items.size());
            for (TransactionItem item : items) {
                String taxLabel = (item.getAppliedTaxType() == TaxType.TAKE_AWAY)
                        ? "7% MwSt"
                        : "19% MwSt";

                BigDecimal unitRate = getRate(item.getAppliedTaxType());
                BigDecimal unitGross = item.getUnitNetPrice()
                        .multiply(BigDecimal.ONE.add(unitRate))
                        .setScale(2, RoundingMode.HALF_UP);

                String productName = item.getProductName();
                String truncatedName = (productName != null && productName.length() > 20)
                        ? productName.substring(0, 20)
                        : (productName != null ? productName : "Unbekannt");

                String line = String.format("%-20s %3d x %8.2f €  (%s)",
                        truncatedName,
                        item.getQuantity(),
                        unitGross,
                        taxLabel);
                lines.add(line);
            }
        } else {
            log.warn("⚠️ Keine Artikel in der Transaktion {} enthalten", transaction.getId());
            lines.add("(keine Artikel)");
        }

        // ─── Summen ─────────────────────────────────────────────────────────
        lines.add("---------------------------------");
        lines.add(String.format("Netto:          %10.2f €", safeBigDecimal(transaction.getTotalNet())));
        // ⭐ Korrigiert: % muss escaped werden mit %%
        lines.add(String.format("MwSt (7/19%%):   %10.2f €", safeBigDecimal(transaction.getTotalTax())));
        lines.add("---------------------------------");
        lines.add(String.format("GESAMT:         %10.2f €", safeBigDecimal(transaction.getTotalGross())));
        lines.add("---------------------------------");
        lines.add("Zahlung: " + safeString(transaction.getPaymentMethod()));
        lines.add("---------------------------------");

        // ─── TSE-Signatur ──────────────────────────────────────────────────
        if (transaction.getTseSignature() != null) {
            String sig = transaction.getTseSignature().length() > 30
                    ? transaction.getTseSignature().substring(0, 30) + "..."
                    : transaction.getTseSignature();
            lines.add("TSE-Sig: " + sig);
        }
        lines.add("=================================");
        lines.add("   Vielen Dank für Ihren Einkauf!");
        lines.add("   Bitte bewahren Sie den Beleg auf.");
        lines.add("=================================");

        // ─── DTO erstellen ──────────────────────────────────────────────────
        return new ReceiptDto(
                STORE_NAME,
                timestamp,
                String.valueOf(tseNumber > 0 ? tseNumber : transaction.getId()),
                lines,
                safeString(transaction.getTotalNet()),
                safeString(transaction.getTotalTax()),
                safeString(transaction.getTotalGross()),
                safeString(transaction.getPaymentMethod()),
                transaction.getTseSignature(),
                null
        );
    }

    // ─── Hilfsmethoden ──────────────────────────────────────────────────────

    private BigDecimal getRate(TaxType type) {
        return type == TaxType.TAKE_AWAY ? new BigDecimal("0.07") : new BigDecimal("0.19");
    }

    private BigDecimal safeBigDecimal(BigDecimal value) {
        return value != null ? value : BigDecimal.ZERO;
    }

    private String safeString(Object obj) {
        return obj != null ? obj.toString() : "";
    }
}