package com.example.quanlydonhang.api;

import java.util.List;

/** Doanh thu (khoi "revenue" cua /api/reports/overview va /revenue). */
public class RevenueResponse {

    private String from;
    private String to;
    private long completedOrders;
    private long revenue;
    private long goodsRevenue;
    private long grossSales;
    private long discountTotal;
    private long shippingFeeTotal;
    private long quantitySold;
    private long averageOrderValue;
    private Long estimatedCost;
    private Long estimatedGrossProfit;
    private Double estimatedGrossMarginPercent;
    private long linesMissingCost;
    private List<DayLine> daily;

    public String getFrom() {
        return from;
    }

    public String getTo() {
        return to;
    }

    public long getCompletedOrders() {
        return completedOrders;
    }

    public long getRevenue() {
        return revenue;
    }

    public long getGoodsRevenue() {
        return goodsRevenue;
    }

    public long getGrossSales() {
        return grossSales;
    }

    public long getDiscountTotal() {
        return discountTotal;
    }

    public long getShippingFeeTotal() {
        return shippingFeeTotal;
    }

    public long getQuantitySold() {
        return quantitySold;
    }

    public long getAverageOrderValue() {
        return averageOrderValue;
    }

    /** null neu co dong hang thieu gia von. */
    public Long getEstimatedCost() {
        return estimatedCost;
    }

    /** null neu co dong hang thieu gia von. */
    public Long getEstimatedGrossProfit() {
        return estimatedGrossProfit;
    }

    public Double getEstimatedGrossMarginPercent() {
        return estimatedGrossMarginPercent;
    }

    public long getLinesMissingCost() {
        return linesMissingCost;
    }

    public List<DayLine> getDaily() {
        return daily;
    }

    public static class DayLine {
        private String date;
        private long completedOrders;
        private long revenue;

        public String getDate() {
            return date;
        }

        public long getCompletedOrders() {
            return completedOrders;
        }

        public long getRevenue() {
            return revenue;
        }
    }
}