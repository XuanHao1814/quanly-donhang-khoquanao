package com.example.quanlydonhang.api;

/** Du lieu gui len de nhap kho (POST /api/stock/import). */
public class StockImportRequest {

    private final long variantId;
    private final int quantity;
    private final String note; // null = khong co ghi chu

    public StockImportRequest(long variantId, int quantity, String note) {
        this.variantId = variantId;
        this.quantity = quantity;
        this.note = note;
    }

    public long getVariantId() {
        return variantId;
    }

    public int getQuantity() {
        return quantity;
    }

    public String getNote() {
        return note;
    }
}