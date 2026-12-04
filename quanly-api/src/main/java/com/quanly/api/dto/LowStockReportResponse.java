package com.quanly.api.dto;

import java.util.List;

public record LowStockReportResponse(
        int limit,
        long totalLowStock,
        long outOfStockCount,
        List<Item> items) {

    public record Item(
            long variantId,
            long productId,
            String productName,
            String sku,
            String color,
            String size,
            int stockQuantity,
            int lowStockThreshold,
            int shortage,
            boolean outOfStock) {
    }
}