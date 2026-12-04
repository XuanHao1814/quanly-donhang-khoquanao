package com.quanly.api.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.quanly.api.dto.OrderActionRequest;
import com.quanly.api.dto.OrderResponse;
import com.quanly.api.exception.ApiException;
import com.quanly.api.service.OrderStatusService;
import com.quanly.api.dto.OrderCancelRequest;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/orders")
public class OrderStatusController {

    private final OrderStatusService statusService;

    public OrderStatusController(OrderStatusService statusService) {
        this.statusService = statusService;
    }

    @PostMapping("/{id}/confirm")
    public ResponseEntity<OrderResponse> confirm(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable("id") String id,
            @Valid @RequestBody(required = false) OrderActionRequest request) {
        return ResponseEntity.ok(statusService.confirm(currentUserId(jwt), id, noteOf(request)));
    }

    @PostMapping("/{id}/ship")
    public ResponseEntity<OrderResponse> ship(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable("id") String id,
            @Valid @RequestBody(required = false) OrderActionRequest request) {
        return ResponseEntity.ok(statusService.ship(currentUserId(jwt), id, noteOf(request)));
    }

    @PostMapping("/{id}/complete")
    public ResponseEntity<OrderResponse> complete(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable("id") String id,
            @Valid @RequestBody(required = false) OrderActionRequest request) {
        return ResponseEntity.ok(statusService.complete(currentUserId(jwt), id, noteOf(request)));
    }
    @PostMapping("/{id}/cancel")
    public ResponseEntity<OrderResponse> cancel(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable("id") String id,
            @Valid @RequestBody OrderCancelRequest request) {
        return ResponseEntity.ok(statusService.cancel(currentUserId(jwt), id, request.reason()));
    }
    private static String noteOf(OrderActionRequest request) {
        return request == null ? null : request.note();
    }

    private static Long currentUserId(Jwt jwt) {
        try {
            return Long.valueOf(jwt.getSubject());
        } catch (Exception e) {
            throw new ApiException(401, "UNAUTHORIZED", "Phiên đăng nhập không hợp lệ");
        }
    }
}