package com.example.quanlydonhang.api;

/** Mot dong lich su kho do may chu tra ve (nhap kho, dieu chinh, lich su). */
public class MovementResponse {

    private long id;
    private long variantId;
    private String sku;
    private String productName;
    private String color;
    private String size;
    private String movementType;
    private int quantityChange;
    private int quantityBefore;
    private int quantityAfter;
    private String note;
    private Long orderId;
    private long createdById;
    private String createdByUsername;
    private String createdAt; // dang 2026-11-13T00:05:29

    public long getId() {
        return id;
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

    public String getMovementType() {
        return movementType == null ? "" : movementType;
    }

    public int getQuantityChange() {
        return quantityChange;
    }

    public int getQuantityBefore() {
        return quantityBefore;
    }

    public int getQuantityAfter() {
        return quantityAfter;
    }

    /** Ghi chu, rong neu khong co. */
    public String getNote() {
        return note == null ? "" : note;
    }

    public String getCreatedByUsername() {
        return createdByUsername == null ? "" : createdByUsername;
    }

    /** Doi 2026-11-13T00:05:29 thanh 13/11/2026 00:05. */
    public String getCreatedAtText() {
        if (createdAt == null || createdAt.length() < 16) {
            return createdAt == null ? "" : createdAt;
        }
        return createdAt.substring(8, 10) + "/" + createdAt.substring(5, 7) + "/"
                + createdAt.substring(0, 4) + " " + createdAt.substring(11, 16);
    }
}