package com.example.quanlydonhang;

/** Mot don hang trong danh sach. */
public class OrderItem {

    // Cung ten voi trang thai trong API.
    public static final String DRAFT = "DRAFT";
    public static final String CONFIRMED = "CONFIRMED";
    public static final String SHIPPING = "SHIPPING";
    public static final String COMPLETED = "COMPLETED";
    public static final String CANCELLED = "CANCELLED";

    private final long id;
    private final String orderCode; // rong neu la du lieu mau
    private final String customerName;
    private final String status;
    private final long totalAmount;
    private final int itemCount; // am neu khong co thong tin (don lay tu API)
    private final String createdAt;

    /** Constructor cu cho du lieu mau (khong co ma don). */
    public OrderItem(long id, String customerName, String status, long totalAmount,
                     int itemCount, String createdAt) {
        this(id, "", customerName, status, totalAmount, itemCount, createdAt);
    }

    public OrderItem(long id, String orderCode, String customerName, String status,
                     long totalAmount, int itemCount, String createdAt) {
        this.id = id;
        this.orderCode = orderCode == null ? "" : orderCode;
        this.customerName = customerName;
        this.status = status;
        this.totalAmount = totalAmount;
        this.itemCount = itemCount;
        this.createdAt = createdAt;
    }

    public long getId() {
        return id;
    }

    public String getOrderCode() {
        return orderCode;
    }

    public String getCustomerName() {
        return customerName;
    }

    public String getStatus() {
        return status;
    }

    public long getTotalAmount() {
        return totalAmount;
    }

    public int getItemCount() {
        return itemCount;
    }

    public String getCreatedAt() {
        return createdAt;
    }
}