package com.example.quanlydonhang.api;

import com.example.quanlydonhang.VariantItem;

import java.math.BigDecimal;

/** Bien the do may chu tra ve. Voi STAFF, costPrice khong duoc gui nen la null. */
public class VariantResponse {

    private long id;
    private long productId;
    private String productName;
    private String sku;
    private String color;
    private String size;
    private BigDecimal price;
    private BigDecimal costPrice;
    private int stockQuantity;
    private int lowStockThreshold;
    private boolean lowStock;
    private boolean active;

    public long getId() {
        return id;
    }

    public long getProductId() {
        return productId;
    }

    public String getSku() {
        return sku == null ? "" : sku;
    }
    public String getProductName() {
        return productName == null ? "" : productName;
    }

    public String getColor() {
        return color == null ? "" : color;
    }

    public String getSize() {
        return size == null ? "" : size;
    }
    public int getStockQuantity() {
        return stockQuantity;
    }

    public boolean isActive() {
        return active;
    }

    /** Gia ban theo dong (may chu luu so nguyen dong). */
    public long getPriceValue() {
        return price == null ? 0L : price.longValue();
    }

    public VariantItem toItem() {
        return new VariantItem(productId, id,
                sku == null ? "" : sku,
                color == null ? "" : color,
                size == null ? "" : size,
                getPriceValue(),
                costPrice == null ? null : Long.valueOf(costPrice.longValue()),
                stockQuantity, lowStockThreshold, active);
    }
}