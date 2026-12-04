package com.quanly.api.dto;

import java.util.List;

public record RevenueResponse(
        String from,
        String to,
        long completedOrders,
        long revenue,
        long goodsRevenue,
        long grossSales,
        long discountTotal,
        long shippingFeeTotal,
        long quantitySold,
        long averageOrderValue,
        Long estimatedCost,
        Long estimatedGrossProfit,
        Double estimatedGrossMarginPercent,
        long linesMissingCost,
        List<DayLine> daily) {

    public record DayLine(String date, long completedOrders, long revenue) {
    }
}