package com.quanly.api.dto;

import java.math.BigDecimal;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.quanly.api.entity.ProductVariant;

/** Cac truong null (nhu costPrice khi khong duoc xem) khong xuat hien trong JSON. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record VariantResponse(
        Long id,
        Long productId,
        String productName,
        String sku,
        String color,
        String size,
        BigDecimal price,
        BigDecimal costPrice,
        int stockQuantity,
        int lowStockThreshold,
        boolean lowStock,
        boolean active) {

    public static VariantResponse from(ProductVariant variant, boolean includeCost) {
        int stock = variant.getStockQuantity() == null ? 0 : variant.getStockQuantity();
        int threshold = variant.getLowStockThreshold() == null ? 0 : variant.getLowStockThreshold();
        return new VariantResponse(
                variant.getId(),
                variant.getProduct().getId(),
                variant.getProduct().getName(),
                variant.getSku(),
                variant.getColor(),
                variant.getSize(),
                variant.getPrice(),
                includeCost ? variant.getCostPrice() : null,
                stock,
                threshold,
                stock <= threshold,
                Boolean.TRUE.equals(variant.getActive()));
    }
}