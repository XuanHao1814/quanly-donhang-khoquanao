package com.example.quanlydonhang.api;

import com.example.quanlydonhang.StockItem;

/** Ton kho cua mot bien the do may chu tra ve (GET /api/stock/levels). */
public class StockLevelResponse {

    private long variantId;
    private long productId;
    private String productName;
    private String sku;
    private String color;
    private String size;
    private int stockQuantity;
    private int lowStockThreshold;
    private boolean lowStock;
    private boolean active;

    public StockItem toItem() {
        return new StockItem(variantId, productId,
                productName == null ? "" : productName,
                sku == null ? "" : sku,
                color == null ? "" : color,
                size == null ? "" : size,
                stockQuantity, lowStockThreshold, active);
    }
}