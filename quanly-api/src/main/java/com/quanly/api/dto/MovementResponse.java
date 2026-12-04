package com.quanly.api.dto;

import java.time.LocalDateTime;

import com.quanly.api.entity.StockMovement;

public record MovementResponse(
        Long id,
        Long variantId,
        String sku,
        String productName,
        String color,
        String size,
        String movementType,
        int quantityChange,
        int quantityBefore,
        int quantityAfter,
        String note,
        Long orderId,
        Long createdById,
        String createdByUsername,
        LocalDateTime createdAt) {

    public static MovementResponse from(StockMovement movement) {
        return new MovementResponse(
                movement.getId(),
                movement.getVariant().getId(),
                movement.getVariant().getSku(),
                movement.getVariant().getProduct().getName(),
                movement.getVariant().getColor(),
                movement.getVariant().getSize(),
                movement.getMovementType(),
                movement.getQuantityChange(),
                movement.getQuantityBefore(),
                movement.getQuantityAfter(),
                movement.getNote(),
                movement.getOrder() == null ? null : movement.getOrder().getId(),
                movement.getCreatedBy().getId(),
                movement.getCreatedBy().getUsername(),
                movement.getCreatedAt());
    }
}