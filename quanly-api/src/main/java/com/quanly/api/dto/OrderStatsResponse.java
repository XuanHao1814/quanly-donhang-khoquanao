package com.quanly.api.dto;

import java.util.List;

public record OrderStatsResponse(
        String from,
        String to,
        long totalOrders,
        double cancelRatePercent,
        long processingOrders,
        long processingValue,
        List<StatusLine> byStatus) {

    public record StatusLine(String status, long orderCount, long totalValue) {
    }
}