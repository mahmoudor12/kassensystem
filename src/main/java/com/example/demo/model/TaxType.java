package com.example.demo.model;


public enum TaxType {
    FOR_HERE("19%"),   // تناول داخل (19%)
    TAKE_AWAY("7%");  // طلب خارج (7%)

    public final String label;
    TaxType(String label) { this.label = label; }
}