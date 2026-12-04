package com.quanly.api.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.quanly.api.dto.OrderStatsResponse;
import com.quanly.api.dto.TopProductsResponse;
import com.quanly.api.dto.RevenueResponse;
import com.quanly.api.service.ReportService;

/** Bao cao thong ke: chi chu cua hang (OWNER) xem duoc. */
@RestController
@RequestMapping("/api/reports")
@PreAuthorize("hasRole('OWNER')")
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping("/orders-summary")
    public ResponseEntity<OrderStatsResponse> ordersSummary(
            @RequestParam(name = "from", required = false) String from,
            @RequestParam(name = "to", required = false) String to) {
        return ResponseEntity.ok(reportService.orderStats(from, to));
    }

    @GetMapping("/revenue")
    public ResponseEntity<RevenueResponse> revenue(
            @RequestParam(name = "from", required = false) String from,
            @RequestParam(name = "to", required = false) String to) {
        return ResponseEntity.ok(reportService.revenue(from, to));
    }

    @GetMapping("/top-products")
    public ResponseEntity<TopProductsResponse> topProducts(
            @RequestParam(name = "from", required = false) String from,
            @RequestParam(name = "to", required = false) String to,
            @RequestParam(name = "limit", required = false) String limit) {
        return ResponseEntity.ok(reportService.topProducts(from, to, limit));
    }
}