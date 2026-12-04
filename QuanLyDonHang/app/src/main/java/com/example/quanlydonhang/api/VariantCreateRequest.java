package com.example.quanlydonhang.api;

/** Du lieu gui len de them bien the (POST /api/variants). */
public class VariantCreateRequest {

    private final long productId;
    private final String sku;
    private final String color;
    private final String size;
    private final long price;
    private final Long costPrice;          // null = chua nhap gia von
    private final Integer lowStockThreshold; // null = dung mac dinh cua may chu

    public VariantCreateRequest(long productId, String sku, String color, String size,
                                long price, Long costPrice, Integer lowStockThreshold) {
        this.productId = productId;
        this.sku = sku;
        this.color = color;
        this.size = size;
        this.price = price;
        this.costPrice = costPrice;
        this.lowStockThreshold = lowStockThreshold;
    }

    public long getProductId() {
        return productId;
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

    public Integer getLowStockThreshold() {
        return lowStockThreshold;
    }
}