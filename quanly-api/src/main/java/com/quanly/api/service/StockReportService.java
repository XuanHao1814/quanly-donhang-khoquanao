package com.quanly.api.service;

import java.util.Comparator;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.quanly.api.dto.LowStockReportResponse;
import com.quanly.api.entity.ProductVariant;
import com.quanly.api.exception.ApiException;
import com.quanly.api.repository.ProductVariantRepository;

/** Chi DOC: bao cao ton kho thap. Dung chung quy tac voi API ton kho (Giai doan 8). */
@Service
public class StockReportService {

    private static final int DEFAULT_LIMIT = 50;
    private static final int MAX_LIMIT = 200;

    public record StockCounts(long active, long lowStock, long outOfStock) {
    }

    private final ProductVariantRepository variantRepository;

    public StockReportService(ProductVariantRepository variantRepository) {
        this.variantRepository = variantRepository;
    }

    @Transactional(readOnly = true)
    public LowStockReportResponse lowStock(String limitText) {
        int limit = parseLimit(limitText);

        // activeMode = 1 (dang kinh doanh), lowStockOnly = true: cung quy tac voi /api/variants?lowStock=true
        List<ProductVariant> low = variantRepository.search("", 0L, 1, true);

        List<ProductVariant> sorted = low.stream()
                .sorted(Comparator.comparingInt(ProductVariant::getStockQuantity)
                        .thenComparing(ProductVariant::getId))
                .toList();

        long outOfStock = sorted.stream().filter(v -> v.getStockQuantity() <= 0).count();

        List<LowStockReportResponse.Item> items = sorted.stream()
                .limit(limit)
                .map(StockReportService::toItem)
                .toList();

        return new LowStockReportResponse(limit, sorted.size(), outOfStock, items);
    }

    @Transactional(readOnly = true)
    public StockCounts counts() {
        long active = variantRepository.search("", 0L, 1, false).size();
        List<ProductVariant> low = variantRepository.search("", 0L, 1, true);
        long outOfStock = low.stream().filter(v -> v.getStockQuantity() <= 0).count();
        return new StockCounts(active, low.size(), outOfStock);
    }

    private static LowStockReportResponse.Item toItem(ProductVariant v) {
        int stock = v.getStockQuantity();
        int threshold = v.getLowStockThreshold();
        return new LowStockReportResponse.Item(
                v.getId(),
                v.getProduct().getId(),
                v.getProduct().getName(),
                v.getSku(),
                v.getColor(),
                v.getSize(),
                stock,
                threshold,
                Math.max(0, threshold - stock),
                stock <= 0);
    }

    private static int parseLimit(String text) {
        if (text == null || text.isBlank()) {
            return DEFAULT_LIMIT;
        }
        try {
            int value = Integer.parseInt(text.trim());
            if (value < 1 || value > MAX_LIMIT) {
                throw new NumberFormatException();
            }
            return value;
        } catch (NumberFormatException e) {
            throw new ApiException(400, "INVALID_LIMIT", "limit phải là số từ 1 đến " + MAX_LIMIT);
        }
    }
}