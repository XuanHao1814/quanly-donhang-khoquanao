package com.example.quanlydonhang.api;

/** Tong quan do GET /api/reports/overview tra ve (chi OWNER). */
public class OverviewResponse {

    private OrderStatsResponse orders;
    private RevenueResponse revenue;
    private long activeVariants;
    private long lowStockVariants;
    private long outOfStockVariants;

    public OrderStatsResponse getOrders() {
        return orders;
    }

    public RevenueResponse getRevenue() {
        return revenue;
    }

    public long getActiveVariants() {
        return activeVariants;
    }

    /** Bien the dang kinh doanh co ton nho hon hoac bang nguong (gom ca het hang). */
    public long getLowStockVariants() {
        return lowStockVariants;
    }

    public long getOutOfStockVariants() {
        return outOfStockVariants;
    }
}