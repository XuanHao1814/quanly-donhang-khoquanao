package com.quanly.api.dto;

import java.util.List;

public record TopProductsResponse(
        String from,
        String to,
        int limit,
        long totalQuantitySold,
        List<ProductLine> products,
        List<VariantLine> variants) {

    public record ProductLine(
            long productId,
            String productName,
            long quantitySold,
            long orderCount,
            long salesAmount) {
    }

    public record VariantLine(
            long variantId,
            String sku,
            String productName,
            String color,
            String size,
            long quantitySold,
            long orderCount,
            long salesAmount) {
    }
}