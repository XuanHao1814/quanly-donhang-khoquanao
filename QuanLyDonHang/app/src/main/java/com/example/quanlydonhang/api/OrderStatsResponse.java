package com.example.quanlydonhang.api;

import java.util.List;

/** Thong ke don theo trang thai (khoi "orders" cua /api/reports/overview va /orders-summary). */
public class OrderStatsResponse {

    private String from;
    private String to;
    private long totalOrders;
    private double cancelRatePercent;
    private long processingOrders;
    private long processingValue;
    private List<StatusLine> byStatus;

    public String getFrom() {
        return from;
    }

    public String getTo() {
        return to;
    }

    public long getTotalOrders() {
        return totalOrders;
    }

    public double getCancelRatePercent() {
        return cancelRatePercent;
    }

    public long getProcessingOrders() {
        return processingOrders;
    }

    public long getProcessingValue() {
        return processingValue;
    }

    public List<StatusLine> getByStatus() {
        return byStatus;
    }

    public static class StatusLine {
        private String status;
        private long orderCount;
        private long totalValue;

        public String getStatus() {
            return status;
        }

        public long getOrderCount() {
            return orderCount;
        }

        public long getTotalValue() {
            return totalValue;
        }
    }
}