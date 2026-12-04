package com.quanly.api.dto;

public record OverviewResponse(
        OrderStatsResponse orders,
        RevenueResponse revenue,
        long activeVariants,
        long lowStockVariants,
        long outOfStockVariants) {
}