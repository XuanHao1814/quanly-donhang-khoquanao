package com.example.quanlydonhang.api;

/** Du lieu gui len de sua bien the (PUT /api/variants/{id}). Khong co productId. */
public class VariantUpdateRequest {

    private final String sku;
    private final String color;
    private final String size;
    private final long price;
    private final Long costPrice;          // null = xoa gia von (chua nhap)
    private final Integer lowStockThreshold; // null = giu nguyen nguong cu

    public VariantUpdateRequest(String sku, String color, String size,
                                long price, Long costPrice, Integer lowStockThreshold) {
        this.sku = sku;
        this.color = color;
        this.size = size;
        this.price = price;
        this.costPrice = costPrice;
        this.lowStockThreshold = lowStockThreshold;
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