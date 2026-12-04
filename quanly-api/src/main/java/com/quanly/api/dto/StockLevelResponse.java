package com.quanly.api.dto;

import com.quanly.api.entity.ProductVariant;

public record StockLevelResponse(
        Long variantId,
        Long productId,
        String productName,
        String sku,
        String color,
        String size,
        int stockQuantity,
        int lowStockThreshold,
        boolean lowStock,
        boolean active) {

    public static StockLevelResponse from(ProductVariant v) {
        int stock = v.getStockQuantity();
        int threshold = v.getLowStockThreshold();
        return new StockLevelResponse(
                v.getId(),
                v.getProduct().getId(),
                v.getProduct().getName(),
                v.getSku(),
                v.getColor(),
                v.getSize(),
                stock,
                threshold,
                stock <= threshold,
                v.getActive());
    }
}