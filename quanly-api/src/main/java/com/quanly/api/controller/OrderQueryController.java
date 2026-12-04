package com.quanly.api.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.quanly.api.dto.OrderResponse;
import com.quanly.api.dto.OrderSummaryResponse;
import com.quanly.api.service.OrderQueryService;

@RestController
@RequestMapping("/api/orders")
public class OrderQueryController {

    private final OrderQueryService orderQueryService;

    public OrderQueryController(OrderQueryService orderQueryService) {
        this.orderQueryService = orderQueryService;
    }

    @GetMapping
    public List<OrderSummaryResponse> search(
            @RequestParam(name = "keyword", required = false) String keyword,
            @RequestParam(name = "status", required = false) String status,
            @RequestParam(name = "customerId", required = false) String customerId,
            @RequestParam(name = "from", required = false) String from,
            @RequestParam(name = "to", required = false) String to,
            @RequestParam(name = "limit", required = false) String limit) {
        return orderQueryService.search(keyword, status, customerId, from, to, limit);
    }

    @GetMapping("/{id}")
    public OrderResponse get(@PathVariable("id") String id) {
        return orderQueryService.get(id);
    }

    @GetMapping("/{id}/history")
    public List<OrderResponse.History> history(@PathVariable("id") String id) {
        return orderQueryService.history(id);
    }
}