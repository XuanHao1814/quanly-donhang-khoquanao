package com.example.quanlydonhang.api;

import java.util.ArrayList;
import java.util.List;

/** Chi tiet don hang do may chu tra ve (GET /api/orders/{id} va cac thao tac doi trang thai). */
public class OrderResponse {

    private long id;
    private String orderCode;
    private String status;
    private long customerId;
    private String customerName;
    private String receiverName;
    private String receiverPhone;
    private String shippingAddress;
    private long subtotal;
    private long discountAmount;
    private long shippingFee;
    private long totalAmount;
    private boolean stockDeducted;
    private String note;
    private String createdAt;
    private List<Item> items;
    private List<History> history;

    public long getId() {
        return id;
    }

    public String getOrderCode() {
        return orderCode == null ? "" : orderCode;
    }

    public String getStatus() {
        return status == null ? "" : status;
    }
    public long getCustomerId() {
        return customerId;
    }

    public String getReceiverName() {
        return receiverName == null ? "" : receiverName;
    }

    public long getShippingFee() {
        return shippingFee;
    }

    public long getDiscountAmount() {
        return discountAmount;
    }

    public String getNote() {
        return note == null ? "" : note;
    }
    public String getCustomerName() {
        return customerName == null ? "" : customerName;
    }

    public String getReceiverPhone() {
        return receiverPhone == null ? "" : receiverPhone;
    }

    public String getShippingAddress() {
        return shippingAddress == null ? "" : shippingAddress;
    }

    public long getTotalAmount() {
        return totalAmount;
    }

    public String getCreatedAt() {
        return createdAt == null ? "" : createdAt;
    }

    public List<Item> getItems() {
        return items == null ? new ArrayList<Item>() : items;
    }

    public List<History> getHistory() {
        return history == null ? new ArrayList<History>() : history;
    }

    /** Mot dong hang trong don. */
    public static class Item {
        private long id;
        private long variantId;
        private String sku;
        private String productName;
        private String color;
        private String size;
        private int quantity;
        private long unitPrice;
        private long lineTotal;

        public String getSku() {
            return sku == null ? "" : sku;
        }
        public long getVariantId() {
            return variantId;
        }
        public String getProductName() {
            return productName == null ? "" : productName;
        }

        public String getColor() {
            return color == null ? "" : color;
        }

        public String getSize() {
            return size == null ? "" : size;
        }

        public int getQuantity() {
            return quantity;
        }

        public long getUnitPrice() {
            return unitPrice;
        }
    }

    /** Mot dong lich su doi trang thai. */
    public static class History {
        private long id;
        private String fromStatus;
        private String toStatus;
        private String changedByUsername;
        private String note;
        private String createdAt;

        public long getId() {
            return id;
        }

        public String getToStatus() {
            return toStatus == null ? "" : toStatus;
        }

        public String getChangedByUsername() {
            return changedByUsername == null ? "" : changedByUsername;
        }

        public String getNote() {
            return note == null ? "" : note;
        }

        public String getCreatedAt() {
            return createdAt == null ? "" : createdAt;
        }
    }
}