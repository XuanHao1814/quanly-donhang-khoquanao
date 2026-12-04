package com.quanly.api.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.quanly.api.dto.DeleteResponse;
import com.quanly.api.dto.UpdateStatusRequest;
import com.quanly.api.dto.VariantCreateRequest;
import com.quanly.api.dto.VariantResponse;
import com.quanly.api.dto.VariantUpdateRequest;
import com.quanly.api.service.VariantService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/variants")
public class VariantController {

    private final VariantService variantService;

    public VariantController(VariantService variantService) {
        this.variantService = variantService;
    }

    @GetMapping
    public List<VariantResponse> list(Authentication authentication,
                                      @RequestParam(defaultValue = "") String keyword,
                                      @RequestParam(required = false) Long productId,
                                      @RequestParam(required = false) Boolean active,
                                      @RequestParam(defaultValue = "false") boolean lowStock) {
        return variantService.list(keyword, productId, active, lowStock, isOwner(authentication));
    }

    @GetMapping("/{id}")
    public VariantResponse get(Authentication authentication, @PathVariable Long id) {
        return variantService.get(id, isOwner(authentication));
    }

    @PostMapping
    @PreAuthorize("hasRole('OWNER')")
    public ResponseEntity<VariantResponse> create(@Valid @RequestBody VariantCreateRequest request) {
        VariantResponse created = variantService.create(
                request.productId(), request.sku(), request.color(), request.size(),
                request.price(), request.costPrice(), request.lowStockThreshold());
        return ResponseEntity.status(201).body(created);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('OWNER')")
    public VariantResponse update(@PathVariable Long id,
                                  @Valid @RequestBody VariantUpdateRequest request) {
        return variantService.update(id, request.sku(), request.color(), request.size(),
                request.price(), request.costPrice(), request.lowStockThreshold());
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('OWNER')")
    public VariantResponse setStatus(@PathVariable Long id,
                                     @Valid @RequestBody UpdateStatusRequest request) {
        return variantService.setActive(id, request.active());
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('OWNER')")
    public DeleteResponse delete(@PathVariable Long id) {
        return variantService.delete(id);
    }

    private static boolean isOwner(Authentication authentication) {
        return authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_OWNER".equals(authority.getAuthority()));
    }
}