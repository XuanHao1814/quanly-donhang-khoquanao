package com.example.quanlydonhang;

/** Ton kho cua mot bien the (du lieu lay tu may chu). */
public class StockItem {

    private final long id; // id bien the
    private final long productId;
    private final String productName;
    private final String sku;
    private final String color;
    private final String size;
    private final int stockQuantity;
    private final int lowStockThreshold;
    private final boolean active;

    public StockItem(long id, long productId, String productName, String sku, String color,
                     String size, int stockQuantity, int lowStockThreshold, boolean active) {
        this.id = id;
        this.productId = productId;
        this.productName = productName;
        this.sku = sku;
        this.color = color;
        this.size = size;
        this.stockQuantity = stockQuantity;
        this.lowStockThreshold = lowStockThreshold;
        this.active = active;
    }

    /** Cung quy tac voi API: ton kho nho hon hoac bang nguong canh bao la sap het hang. */
    public boolean isLowStock() {
        return stockQuantity <= lowStockThreshold;
    }

    public long getId() {
        return id;
    }

    public long getProductId() {
        return productId;
    }

    public String getProductName() {
        return productName;
    }

    public String getSku() {
        return sku;
    }

    public String getColor() {
        return color;
    }

    public String getSize() {
        return size;
    }

    public int getStockQuantity() {
        return stockQuantity;
    }

    public int getLowStockThreshold() {
        return lowStockThreshold;
    }

    public boolean isActive() {
        return active;
    }
}