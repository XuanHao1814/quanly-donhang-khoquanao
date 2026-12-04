package com.example.quanlydonhang.api;

import java.util.List;

/** San pham ban chay do GET /api/reports/top-products tra ve (chi OWNER). */
public class TopProductsResponse {

    private String from;
    private String to;
    private int limit;
    private long totalQuantitySold;
    private List<ProductLine> products;
    private List<VariantLine> variants;

    public String getFrom() {
        return from;
    }

    public String getTo() {
        return to;
    }

    public int getLimit() {
        return limit;
    }

    public long getTotalQuantitySold() {
        return totalQuantitySold;
    }

    public List<ProductLine> getProducts() {
        return products;
    }

    public List<VariantLine> getVariants() {
        return variants;
    }

    public static class ProductLine {
        private long productId;
        private String productName;
        private long quantitySold;
        private long orderCount;
        private long salesAmount;

        public long getProductId() {
            return productId;
        }

        public String getProductName() {
            return productName;
        }

        public long getQuantitySold() {
            return quantitySold;
        }

        public long getOrderCount() {
            return orderCount;
        }

        public long getSalesAmount() {
            return salesAmount;
        }
    }

    public static class VariantLine {
        private long variantId;
        private String sku;
        private String productName;
        private String color;
        private String size;
        private long quantitySold;
        private long orderCount;
        private long salesAmount;

        public long getVariantId() {
            return variantId;
        }

        public String getSku() {
            return sku;
        }

        public String getProductName() {
            return productName;
        }

        public String getColor() {
            return color;
        }

        public String getSize() {
            return size;
        }

        public long getQuantitySold() {
            return quantitySold;
        }

        public long getOrderCount() {
            return orderCount;
        }

        public long getSalesAmount() {
            return salesAmount;
        }
    }
}