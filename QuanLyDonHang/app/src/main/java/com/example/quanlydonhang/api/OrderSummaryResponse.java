package com.example.quanlydonhang.api;

import com.example.quanlydonhang.OrderItem;

/** Don hang tom tat do may chu tra ve (GET /api/orders). */
public class OrderSummaryResponse {

    private long id;
    private String orderCode;
    private String status;
    private long customerId;
    private String customerName;
    private long totalAmount;
    private String createdAt;

    public OrderItem toItem() {
        return new OrderItem(id,
                orderCode == null ? "" : orderCode,
                customerName == null ? "" : customerName,
                status == null ? OrderItem.DRAFT : status,
                totalAmount,
                -1, // API tom tat khong tra so dong hang
                ApiDates.display(createdAt));
    }
}