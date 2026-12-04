package com.example.quanlydonhang;

/** Mot dong san pham trong don hang (du lieu mau). */
public class OrderLine {

    private final String productName;
    private final String sku;
    private final String color;
    private final String size;
    private final int quantity;
    private final long unitPrice;

    public OrderLine(String productName, String sku, String color, String size,
                     int quantity, long unitPrice) {
        this.productName = productName;
        this.sku = sku;
        this.color = color;
        this.size = size;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
    }

    public long getLineTotal() {
        return unitPrice * quantity;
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

    public int getQuantity() {
        return quantity;
    }

    public long getUnitPrice() {
        return unitPrice;
    }
}