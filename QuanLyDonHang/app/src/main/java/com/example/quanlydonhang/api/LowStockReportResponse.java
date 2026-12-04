package com.example.quanlydonhang.api;

import java.util.List;

/** Bao cao ton kho thap do GET /api/reports/low-stock tra ve (chi OWNER). */
public class LowStockReportResponse {

    private int limit;
    private long totalLowStock;
    private long outOfStockCount;
    private List<Item> items;

    public int getLimit() {
        return limit;
    }

    /** Tong so bien the sap het (ke ca het hang), khong bi cat boi limit. */
    public long getTotalLowStock() {
        return totalLowStock;
    }

    public long getOutOfStockCount() {
        return outOfStockCount;
    }

    public List<Item> getItems() {
        return items;
    }

    public static class Item {
        private long variantId;
        private long productId;
        private String productName;
        private String sku;
        private String color;
        private String size;
        private int stockQuantity;
        private int lowStockThreshold;
        private int shortage;
        private boolean outOfStock;

        public long getVariantId() {
            return variantId;
        }

        public long getProductId() {
            return productId;
        }

        public String getProductName() {
            return productName;
        }

        public String getSku() {
            return sku;
        }

        public String getColor() {
            return color;
        }

        public String getSize() {
            return size;
        }

        public int getStockQuantity() {
            return stockQuantity;
        }

        public int getLowStockThreshold() {
            return lowStockThreshold;
        }

        public int getShortage() {
            return shortage;
        }

        public boolean isOutOfStock() {
            return outOfStock;
        }
    }
}