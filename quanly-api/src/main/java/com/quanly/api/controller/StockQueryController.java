package com.quanly.api.controller;

import java.util.List;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.quanly.api.dto.MovementResponse;
import com.quanly.api.dto.StockLevelResponse;
import com.quanly.api.service.StockQueryService;

@RestController
@RequestMapping("/api/stock")
public class StockQueryController {

    private final StockQueryService stockQueryService;

    public StockQueryController(StockQueryService stockQueryService) {
        this.stockQueryService = stockQueryService;
    }

    @GetMapping("/levels")
    public List<StockLevelResponse> levels(
            @RequestParam(name = "keyword", required = false) String keyword,
            @RequestParam(name = "productId", required = false) String productId,
            @RequestParam(name = "status", required = false) String status,
            @RequestParam(name = "lowStockOnly", required = false) String lowStockOnly) {
        return stockQueryService.levels(keyword, productId, status, lowStockOnly);
    }

    @GetMapping("/low-stock")
    public List<StockLevelResponse> lowStock() {
        return stockQueryService.lowStock();
    }

    /** Lich su kho: chi OWNER xem duoc (co ten nguoi thao tac va gio giac). */
    @GetMapping("/movements")
    @PreAuthorize("hasRole('OWNER')")
    public List<MovementResponse> movements(
            @RequestParam(name = "variantId", required = false) String variantId,
            @RequestParam(name = "type", required = false) String type,
            @RequestParam(name = "from", required = false) String from,
            @RequestParam(name = "to", required = false) String to,
            @RequestParam(name = "limit", required = false) String limit) {
        return stockQueryService.movements(variantId, type, from, to, limit);
    }
}