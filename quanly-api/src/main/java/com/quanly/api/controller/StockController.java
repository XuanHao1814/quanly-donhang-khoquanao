package com.quanly.api.controller;

import org.springframework.http.ResponseEntity;

import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.quanly.api.dto.MovementResponse;
import com.quanly.api.dto.StockAdjustRequest;
import com.quanly.api.dto.StockExportRequest;
import com.quanly.api.dto.StockImportRequest;
import com.quanly.api.service.StockService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/stock")
public class StockController {

    private final StockService stockService;

    public StockController(StockService stockService) {
        this.stockService = stockService;
    }

    @PostMapping("/import")
    public ResponseEntity<MovementResponse> importStock(Authentication authentication,
                                                        @Valid @RequestBody StockImportRequest request) {
        MovementResponse result = stockService.importStock(currentUserId(authentication),
                request.variantId(), request.quantity(), request.note());
        return ResponseEntity.status(201).body(result);
    }

    @PostMapping("/export")
    public ResponseEntity<MovementResponse> exportStock(Authentication authentication,
                                                        @Valid @RequestBody StockExportRequest request) {
        MovementResponse result = stockService.exportStock(currentUserId(authentication),
                request.variantId(), request.quantity(), request.note());
        return ResponseEntity.status(201).body(result);
    }

    @PostMapping("/adjust")
    public ResponseEntity<MovementResponse> adjustStock(Authentication authentication,
                                                        @Valid @RequestBody StockAdjustRequest request) {
        MovementResponse result = stockService.adjustStock(currentUserId(authentication),
                request.variantId(), request.newQuantity(), request.reason(), request.note());
        return ResponseEntity.status(201).body(result);
    }

    private static Long currentUserId(Authentication authentication) {
        Jwt jwt = (Jwt) authentication.getPrincipal();
        return Long.valueOf(jwt.getSubject());
    }
}