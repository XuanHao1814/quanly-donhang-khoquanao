package com.example.quanlydonhang.api;

/**
 * Du lieu gui len de dieu chinh ton kho (POST /api/stock/adjust).
 * reason: STOCKTAKE, DAMAGED, LOST hoac OTHER. note co the null.
 */
public class StockAdjustRequest {

    private final long variantId;
    private final int newQuantity;
    private final String reason;
    private final String note;

    public StockAdjustRequest(long variantId, int newQuantity, String reason, String note) {
        this.variantId = variantId;
        this.newQuantity = newQuantity;
        this.reason = reason;
        this.note = note;
    }
}