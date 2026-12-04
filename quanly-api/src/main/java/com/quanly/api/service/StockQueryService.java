package com.quanly.api.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Set;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.quanly.api.dto.MovementResponse;
import com.quanly.api.dto.StockLevelResponse;
import com.quanly.api.exception.ApiException;
import com.quanly.api.repository.ProductVariantRepository;
import com.quanly.api.repository.StockMovementRepository;

/** Chi DOC: tuyet doi khong thay doi ton kho o day. */
@Service
public class StockQueryService {

    private static final Set<String> TYPES = Set.of(
            "IMPORT", "EXPORT_MANUAL", "ADJUSTMENT", "EXPORT_ORDER", "RETURN_ORDER");

    private static final LocalDateTime MIN_TIME = LocalDateTime.of(2000, 1, 1, 0, 0);
    private static final LocalDateTime MAX_TIME = LocalDateTime.of(2100, 1, 1, 0, 0);

    private static final int DEFAULT_LIMIT = 50;
    private static final int MAX_LIMIT = 200;

    private final ProductVariantRepository variantRepository;
    private final StockMovementRepository movementRepository;

    public StockQueryService(ProductVariantRepository variantRepository,
                             StockMovementRepository movementRepository) {
        this.variantRepository = variantRepository;
        this.movementRepository = movementRepository;
    }

    @Transactional(readOnly = true)
    public List<StockLevelResponse> levels(String keyword, String productIdText,
                                           String statusText, String lowStockOnlyText) {
        String cleanKeyword = cleanKeyword(keyword);
        long productId = parseId(productIdText, "productId");
        int activeMode = parseStatus(statusText);
        boolean lowStockOnly = parseBoolean(lowStockOnlyText, "lowStockOnly");

        return variantRepository.search(cleanKeyword, productId, activeMode, lowStockOnly)
                .stream().map(StockLevelResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<StockLevelResponse> lowStock() {
        // activeMode = 1: chi bien the dang kinh doanh.
        return variantRepository.search("", 0L, 1, true)
                .stream().map(StockLevelResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<MovementResponse> movements(String variantIdText, String typeText,
                                            String fromText, String toText, String limitText) {
        long variantId = parseId(variantIdText, "variantId");
        String type = parseType(typeText);
        LocalDate fromDate = parseDate(fromText, "from");
        LocalDate toDate = parseDate(toText, "to");
        int limit = parseLimit(limitText);

        LocalDateTime fromTime = fromDate == null ? MIN_TIME : fromDate.atStartOfDay();
        LocalDateTime toTime = toDate == null ? MAX_TIME : toDate.plusDays(1).atStartOfDay();
        if (fromDate != null && toDate != null && fromDate.isAfter(toDate)) {
            throw new ApiException(400, "INVALID_DATE_RANGE",
                    "Ngày bắt đầu (from) không được sau ngày kết thúc (to)");
        }

        return movementRepository.search(variantId, type, fromTime, toTime, PageRequest.of(0, limit))
                .stream().map(MovementResponse::from).toList();
    }

    // ---------- Doc va kiem tra tham so ----------

    private static String cleanKeyword(String keyword) {
        if (keyword == null) {
            return "";
        }
        String text = keyword.trim();
        if (text.length() > 100) {
            throw new ApiException(400, "INVALID_PARAM", "Từ khóa tối đa 100 ký tự");
        }
        return text;
    }

    private static long parseId(String text, String name) {
        if (text == null || text.isBlank()) {
            return 0L;
        }
        try {
            long value = Long.parseLong(text.trim());
            if (value <= 0) {
                throw new NumberFormatException();
            }
            return value;
        } catch (NumberFormatException e) {
            throw new ApiException(400, "INVALID_PARAM", "Tham số " + name + " phải là số nguyên dương");
        }
    }

    private static int parseStatus(String text) {
        if (text == null || text.isBlank() || text.trim().equalsIgnoreCase("all")) {
            return 0;
        }
        if (text.trim().equalsIgnoreCase("active")) {
            return 1;
        }
        if (text.trim().equalsIgnoreCase("inactive")) {
            return 2;
        }
        throw new ApiException(400, "INVALID_PARAM", "Tham số status chỉ nhận all, active hoặc inactive");
    }

    private static boolean parseBoolean(String text, String name) {
        if (text == null || text.isBlank() || text.trim().equalsIgnoreCase("false")) {
            return false;
        }
        if (text.trim().equalsIgnoreCase("true")) {
            return true;
        }
        throw new ApiException(400, "INVALID_PARAM", "Tham số " + name + " chỉ nhận true hoặc false");
    }

    private static String parseType(String text) {
        if (text == null || text.isBlank()) {
            return "";
        }
        String type = text.trim().toUpperCase();
        if (!TYPES.contains(type)) {
            throw new ApiException(400, "INVALID_TYPE",
                    "Loại không hợp lệ, chỉ nhận IMPORT, EXPORT_MANUAL, ADJUSTMENT, EXPORT_ORDER, RETURN_ORDER");
        }
        return type;
    }

    private static LocalDate parseDate(String text, String name) {
        if (text == null || text.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(text.trim());
        } catch (DateTimeParseException e) {
            throw new ApiException(400, "INVALID_DATE",
                    "Ngày " + name + " không hợp lệ, dùng định dạng yyyy-MM-dd (ví dụ 2026-11-04)");
        }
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