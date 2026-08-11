package com.example.demo.model;

public enum TaxType {
    FOR_HERE("19%"),   // Vor Ort (19% MwSt.)
    TAKE_AWAY("7%"),
    NORMAL("0");  // Außer Haus (7% MwSt.)

    public final String label;

    TaxType(String label) {
        this.label = label;
    }


}