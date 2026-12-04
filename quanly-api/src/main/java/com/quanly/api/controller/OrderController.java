package com.quanly.api.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.quanly.api.dto.OrderCreateRequest;
import com.quanly.api.dto.OrderResponse;
import com.quanly.api.service.OrderService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping
    public ResponseEntity<OrderResponse> create(Authentication authentication,
                                                @Valid @RequestBody OrderCreateRequest request) {
        OrderResponse result = orderService.create(currentUserId(authentication), request);
        return ResponseEntity.status(201).body(result);
    }

    @PutMapping("/{id}")
    public OrderResponse update(Authentication authentication,
                                @PathVariable("id") String id,
                                @Valid @RequestBody OrderCreateRequest request) {
        return orderService.update(currentUserId(authentication), id, request);
    }

    private static Long currentUserId(Authentication authentication) {
        Jwt jwt = (Jwt) authentication.getPrincipal();
        return Long.valueOf(jwt.getSubject());
    }
}