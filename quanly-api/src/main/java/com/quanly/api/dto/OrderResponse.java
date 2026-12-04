package com.quanly.api.dto;

import java.time.LocalDateTime;
import java.util.List;

import com.quanly.api.entity.CustomerOrder;
import com.quanly.api.entity.OrderDetail;
import com.quanly.api.entity.OrderStatusHistory;

public record OrderResponse(
        Long id,
        String orderCode,
        String status,
        Long customerId,
        String customerName,
        String receiverName,
        String receiverPhone,
        String shippingAddress,
        long subtotal,
        long discountAmount,
        long shippingFee,
        long totalAmount,
        boolean stockDeducted,
        String note,
        Long createdById,
        String createdByUsername,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        List<Item> items,
        List<History> history) {

    public record Item(
            Long id,
            Long variantId,
            String sku,
            String productName,
            String color,
            String size,
            int quantity,
            long unitPrice,
            long lineTotal) {
    }

    public record History(
            Long id,
            String fromStatus,
            String toStatus,
            Long changedById,
            String changedByUsername,
            String note,
            LocalDateTime createdAt) {
    }

    public static OrderResponse from(CustomerOrder order,
                                     List<OrderDetail> details,
                                     List<OrderStatusHistory> history) {
        List<Item> items = details.stream()
                .map(d -> new Item(
                        d.getId(),
                        d.getVariant().getId(),
                        d.getSku(),
                        d.getProductName(),
                        d.getColor(),
                        d.getSize(),
                        d.getQuantity(),
                        d.getUnitPrice().longValue(),
                        d.getLineTotal().longValue()))
                .toList();

        List<History> historyItems = history.stream()
                .map(h -> new History(
                        h.getId(),
                        h.getFromStatus(),
                        h.getToStatus(),
                        h.getChangedBy().getId(),
                        h.getChangedBy().getUsername(),
                        h.getNote(),
                        h.getCreatedAt()))
                .toList();

        return new OrderResponse(
                order.getId(),
                order.getOrderCode(),
                order.getStatus(),
                order.getCustomer().getId(),
                order.getCustomer().getFullName(),
                order.getReceiverName(),
                order.getReceiverPhone(),
                order.getShippingAddress(),
                order.getSubtotal().longValue(),
                order.getDiscountAmount().longValue(),
                order.getShippingFee().longValue(),
                order.getTotalAmount().longValue(),
                Boolean.TRUE.equals(order.getStockDeducted()),
                order.getNote(),
                order.getCreatedBy().getId(),
                order.getCreatedBy().getUsername(),
                order.getCreatedAt(),
                order.getUpdatedAt(),
                items,
                historyItems);
    }
}