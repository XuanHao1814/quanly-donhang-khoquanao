package com.quanly.api.dto;

import java.time.LocalDateTime;

import com.quanly.api.entity.CustomerOrder;

public record OrderSummaryResponse(
        Long id,
        String orderCode,
        String status,
        Long customerId,
        String customerName,
        String receiverName,
        String receiverPhone,
        long totalAmount,
        boolean stockDeducted,
        Long createdById,
        String createdByUsername,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {

    public static OrderSummaryResponse from(CustomerOrder order) {
        return new OrderSummaryResponse(
                order.getId(),
                order.getOrderCode(),
                order.getStatus(),
                order.getCustomer().getId(),
                order.getCustomer().getFullName(),
                order.getReceiverName(),
                order.getReceiverPhone(),
                order.getTotalAmount().longValue(),
                Boolean.TRUE.equals(order.getStockDeducted()),
                order.getCreatedBy().getId(),
                order.getCreatedBy().getUsername(),
                order.getCreatedAt(),
                order.getUpdatedAt());
    }
}