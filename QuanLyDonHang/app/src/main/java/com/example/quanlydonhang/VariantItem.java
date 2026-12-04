package com.example.quanlydonhang;

/** Mot bien the san pham (mau + co), du lieu mau. */
public class VariantItem {

    private final long productId;
    private final long id;
    private final String sku;
    private final String color;
    private final String size;
    private final long price;
    private final Long costPrice; // null = chua nhap gia von
    private final int stockQuantity;
    private final int lowStockThreshold;
    private final boolean active;

    public VariantItem(long productId, long id, String sku, String color, String size,
                       long price, Long costPrice, int stockQuantity, int lowStockThreshold,
                       boolean active) {
        this.productId = productId;
        this.id = id;
        this.sku = sku;
        this.color = color;
        this.size = size;
        this.price = price;
        this.costPrice = costPrice;
        this.stockQuantity = stockQuantity;
        this.lowStockThreshold = lowStockThreshold;
        this.active = active;
    }

    /** Cung quy tac voi API: ton kho nho hon hoac bang nguong canh bao la sap het hang. */
    public boolean isLowStock() {
        return stockQuantity <= lowStockThreshold;
    }

    public long getProductId() {
        return productId;
    }

    public long getId() {
        return id;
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

    public long getPrice() {
        return price;
    }

    public Long getCostPrice() {
        return costPrice;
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