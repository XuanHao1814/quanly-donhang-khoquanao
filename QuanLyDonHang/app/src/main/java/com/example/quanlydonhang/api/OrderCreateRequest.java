package com.example.quanlydonhang.api;

import java.util.List;

/**
 * Noi dung gui len POST /api/orders va PUT /api/orders/{id}.
 * Chi gui ma bien the va so luong: don gia va tong tien do may chu tu tinh.
 * Truong null (receiverPhone, note) khong duoc gui, may chu hieu la de trong.
 */
public class OrderCreateRequest {

    private final long customerId;
    private final String receiverName;
    private final String receiverPhone;
    private final String shippingAddress;
    private final long shippingFee;
    private final long discountAmount;
    private final String note;
    private final List<Item> items;

    public OrderCreateRequest(long customerId, String receiverName, String receiverPhone,
                              String shippingAddress, long shippingFee, long discountAmount,
                              String note, List<Item> items) {
        this.customerId = customerId;
        this.receiverName = receiverName;
        this.receiverPhone = receiverPhone;
        this.shippingAddress = shippingAddress;
        this.shippingFee = shippingFee;
        this.discountAmount = discountAmount;
        this.note = note;
        this.items = items;
    }

    /** Mot dong san pham: ma bien the va so luong. */
    public static class Item {
        private final long variantId;
        private final int quantity;

        public Item(long variantId, int quantity) {
            this.variantId = variantId;
            this.quantity = quantity;
        }
    }
}