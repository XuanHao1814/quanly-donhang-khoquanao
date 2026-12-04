package com.quanly.api.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.quanly.api.dto.TopProductsResponse;
import com.quanly.api.dto.OrderStatsResponse;
import com.quanly.api.dto.RevenueResponse;
import com.quanly.api.exception.ApiException;
import com.quanly.api.repository.ReportRepository;

/**
 * Bao cao thong ke (chi doc). Dinh nghia tung so lieu nam trong tai lieu Giai doan 10.
 */
@Service
public class ReportService {

    private static final LocalDate MIN_DATE = LocalDate.of(2000, 1, 1);
    private static final LocalDate MAX_DATE = LocalDate.of(2100, 12, 31);

    private static final List<String> STATUSES =
            List.of("DRAFT", "CONFIRMED", "SHIPPING", "COMPLETED", "CANCELLED");

    private final ReportRepository reportRepository;

    public ReportService(ReportRepository reportRepository) {
        this.reportRepository = reportRepository;
    }

    /** Khoang thoi gian da kiem tra: fromTime <= thoi diem < toTime. */
    private record Range(LocalDate from, LocalDate to, LocalDateTime fromTime, LocalDateTime toTime) {
    }

    // ------------------------------------------------------------------
    // Buoc 1: dem don theo trang thai (theo ngay tao don)
    // ------------------------------------------------------------------
    @Transactional(readOnly = true)
    public OrderStatsResponse orderStats(String fromText, String toText) {
        Range range = parseRange(fromText, toText);

        Map<String, long[]> byStatus = new HashMap<>();
        for (Object[] row : reportRepository.countByStatus(range.fromTime(), range.toTime())) {
            String status = (String) row[0];
            long count = toLong(row[1]);
            long value = toLong(row[2]);
            byStatus.put(status, new long[] {count, value});
        }

        List<OrderStatsResponse.StatusLine> lines = new ArrayList<>();
        long total = 0;
        for (String status : STATUSES) {
            long[] v = byStatus.getOrDefault(status, new long[] {0L, 0L});
            lines.add(new OrderStatsResponse.StatusLine(status, v[0], v[1]));
            total += v[0];
        }

        long[] confirmed = byStatus.getOrDefault("CONFIRMED", new long[] {0L, 0L});
        long[] shipping = byStatus.getOrDefault("SHIPPING", new long[] {0L, 0L});
        long cancelled = byStatus.getOrDefault("CANCELLED", new long[] {0L, 0L})[0];

        double cancelRate = total == 0 ? 0.0 : Math.round(cancelled * 10000.0 / total) / 100.0;

        return new OrderStatsResponse(
                dateText(range.from()),
                dateText(range.to()),
                total,
                cancelRate,
                confirmed[0] + shipping[0],
                confirmed[1] + shipping[1],
                lines);
    }

    // ------------------------------------------------------------------
    // Buoc 2: doanh thu (chi don COMPLETED, theo ngay hoan tat)
    // ------------------------------------------------------------------
    @Transactional(readOnly = true)
    public RevenueResponse revenue(String fromText, String toText) {
        Range range = parseRange(fromText, toText);

        long completedOrders = 0;
        long revenue = 0;
        long grossSales = 0;
        long discountTotal = 0;
        long shippingTotal = 0;
        Map<LocalDate, long[]> days = new TreeMap<>();

        for (Object[] row : reportRepository.completedOrders(range.fromTime(), range.toTime())) {
            long total = toLong(row[0]);
            long subtotal = toLong(row[1]);
            long discount = toLong(row[2]);
            long shipping = toLong(row[3]);
            LocalDateTime completedAt = (LocalDateTime) row[4];

            completedOrders++;
            revenue += total;
            grossSales += subtotal;
            discountTotal += discount;
            shippingTotal += shipping;

            long[] day = days.computeIfAbsent(completedAt.toLocalDate(), k -> new long[2]);
            day[0]++;
            day[1] += total;
        }

        long quantitySold = 0;
        long cost = 0;
        long linesMissingCost = 0;
        for (Object[] row : reportRepository.completedLines(range.fromTime(), range.toTime())) {
            long quantity = toLong(row[0]);
            quantitySold += quantity;
            if (row[1] == null) {
                linesMissingCost++;
            } else {
                cost += quantity * toLong(row[1]);
            }
        }

        long goodsRevenue = grossSales - discountTotal;
        long averageOrderValue = completedOrders == 0 ? 0 : Math.round(revenue / (double) completedOrders);

        Long estimatedCost = null;
        Long estimatedProfit = null;
        Double margin = null;
        if (linesMissingCost == 0) {
            estimatedCost = cost;
            estimatedProfit = goodsRevenue - cost;
            if (goodsRevenue != 0) {
                margin = Math.round(estimatedProfit * 10000.0 / goodsRevenue) / 100.0;
            }
        }

        List<RevenueResponse.DayLine> daily = new ArrayList<>();
        for (Map.Entry<LocalDate, long[]> e : days.entrySet()) {
            daily.add(new RevenueResponse.DayLine(e.getKey().toString(), e.getValue()[0], e.getValue()[1]));
        }

        return new RevenueResponse(
                dateText(range.from()),
                dateText(range.to()),
                completedOrders,
                revenue,
                goodsRevenue,
                grossSales,
                discountTotal,
                shippingTotal,
                quantitySold,
                averageOrderValue,
                estimatedCost,
                estimatedProfit,
                margin,
                linesMissingCost,
                daily);
    }
    // ------------------------------------------------------------------
    // Buoc 3: san pham ban chay (chi don COMPLETED, theo ngay hoan tat)
    // ------------------------------------------------------------------
    private static final int DEFAULT_LIMIT = 5;
    private static final int MAX_LIMIT = 50;

    /** Bo cong don so lieu cho mot san pham hoac mot bien the. */
    private static final class Acc {
        long id;
        String sku;
        String productName;
        String color;
        String size;
        long quantity;
        long sales;
        Set<Long> orders = new HashSet<>();
    }

    @Transactional(readOnly = true)
    public TopProductsResponse topProducts(String fromText, String toText, String limitText) {
        Range range = parseRange(fromText, toText);
        int limit = parseLimit(limitText);

        Map<Long, Acc> variants = new LinkedHashMap<>();
        Map<Long, Acc> products = new LinkedHashMap<>();
        long totalQuantity = 0;

        for (Object[] row : reportRepository.soldLines(range.fromTime(), range.toTime())) {
            long variantId = toLong(row[0]);
            long productId = toLong(row[1]);
            String sku = (String) row[2];
            String productName = (String) row[3];
            String color = (String) row[4];
            String size = (String) row[5];
            long quantity = toLong(row[6]);
            long sales = toLong(row[7]);
            long orderId = toLong(row[8]);

            totalQuantity += quantity;
            addTo(variants, variantId, sku, productName, color, size, quantity, sales, orderId);
            addTo(products, productId, null, productName, null, null, quantity, sales, orderId);
        }

        // Xep hang: so luong giam dan, roi tien hang giam dan, roi id tang dan
        Comparator<Acc> ranking = Comparator.comparingLong((Acc a) -> a.quantity).reversed()
                .thenComparing(Comparator.comparingLong((Acc a) -> a.sales).reversed())
                .thenComparingLong(a -> a.id);

        List<TopProductsResponse.ProductLine> productLines = new ArrayList<>();
        for (Acc a : products.values().stream().sorted(ranking).limit(limit).toList()) {
            productLines.add(new TopProductsResponse.ProductLine(
                    a.id, a.productName, a.quantity, a.orders.size(), a.sales));
        }

        List<TopProductsResponse.VariantLine> variantLines = new ArrayList<>();
        for (Acc a : variants.values().stream().sorted(ranking).limit(limit).toList()) {
            variantLines.add(new TopProductsResponse.VariantLine(
                    a.id, a.sku, a.productName, a.color, a.size, a.quantity, a.orders.size(), a.sales));
        }

        return new TopProductsResponse(
                dateText(range.from()),
                dateText(range.to()),
                limit,
                totalQuantity,
                productLines,
                variantLines);
    }

    private static void addTo(Map<Long, Acc> map, long id, String sku, String productName,
                              String color, String size, long quantity, long sales, long orderId) {
        Acc a = map.computeIfAbsent(id, k -> new Acc());
        a.id = id;
        a.sku = sku;
        a.productName = productName;
        a.color = color;
        a.size = size;
        a.quantity += quantity;
        a.sales += sales;
        a.orders.add(orderId);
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
            throw new ApiException(400, "INVALID_LIMIT",
                    "Tham số limit phải là số nguyên từ 1 đến " + MAX_LIMIT);
        }
    }
    // ------------------------------------------------------------------
    // Ham dung chung
    // ------------------------------------------------------------------
    private static Range parseRange(String fromText, String toText) {
        LocalDate from = parseDate(fromText, "from");
        LocalDate to = parseDate(toText, "to");
        if (from != null && to != null && from.isAfter(to)) {
            throw new ApiException(400, "INVALID_DATE_RANGE",
                    "Ngày bắt đầu (from) không được sau ngày kết thúc (to)");
        }
        LocalDateTime fromTime = (from == null ? MIN_DATE : from).atStartOfDay();
        LocalDateTime toTime = (to == null ? MAX_DATE : to).plusDays(1).atStartOfDay();
        return new Range(from, to, fromTime, toTime);
    }

    private static LocalDate parseDate(String text, String paramName) {
        if (text == null || text.isBlank()) {
            return null;
        }
        try {
            LocalDate date = LocalDate.parse(text.trim());
            if (date.isBefore(MIN_DATE) || date.isAfter(MAX_DATE)) {
                throw new ApiException(400, "INVALID_DATE",
                        "Tham số " + paramName + " phải nằm trong khoảng 2000-01-01 đến 2100-12-31");
            }
            return date;
        } catch (DateTimeParseException e) {
            throw new ApiException(400, "INVALID_DATE",
                    "Tham số " + paramName + " không hợp lệ, định dạng đúng là yyyy-MM-dd (ví dụ 2026-11-05)");
        }
    }

    private static String dateText(LocalDate date) {
        return date == null ? null : date.toString();
    }

    private static long toLong(Object value) {
        return value == null ? 0L : ((Number) value).longValue();
    }
}