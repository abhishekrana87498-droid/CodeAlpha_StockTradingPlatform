package com.codealpha.stocktrading.model;

/** Direction of an order. */
public enum TransactionType {
    BUY("Buy"),
    SELL("Sell");

    private final String label;

    TransactionType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
