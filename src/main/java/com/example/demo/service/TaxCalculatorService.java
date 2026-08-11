package com.example.demo.service;

import com.example.demo.model.TaxType;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Service
public class TaxCalculatorService {

    // Berechnet den Bruttogesamtpreis
    public BigDecimal calculateGross(BigDecimal netPrice, int quantity, TaxType taxType) {
        BigDecimal rate = getTaxRate(taxType);
        BigDecimal quantityDecimal = BigDecimal.valueOf(quantity);

        BigDecimal subTotal = netPrice.multiply(quantityDecimal);
        BigDecimal multiplier = BigDecimal.ONE.add(rate);

        // Multiplikation und kaufmännische Rundung auf 2 Dezimalstellen
        return subTotal.multiply(multiplier).setScale(2, RoundingMode.HALF_UP);
    }

    // Berechnet nur den Steuerbetrag
    public BigDecimal calculateTaxOnly(BigDecimal netPrice, int quantity, TaxType taxType) {
        BigDecimal rate = getTaxRate(taxType);
        BigDecimal quantityDecimal = BigDecimal.valueOf(quantity);

        BigDecimal subTotal = netPrice.multiply(quantityDecimal);

        // Multiplikation und kaufmännische Rundung auf 2 Dezimalstellen
        return subTotal.multiply(rate).setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal getTaxRate(TaxType taxType) {
        if (taxType == TaxType.TAKE_AWAY) {
            return new BigDecimal("0.07");
        } else {
            return new BigDecimal("0.19"); // FOR_HERE
        }
    }
}