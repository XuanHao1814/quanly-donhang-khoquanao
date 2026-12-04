package com.quanly.api.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Set;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.quanly.api.dto.OrderResponse;
import com.quanly.api.dto.OrderSummaryResponse;
import com.quanly.api.entity.CustomerOrder;
import com.quanly.api.entity.OrderDetail;
import com.quanly.api.entity.OrderStatusHistory;
import com.quanly.api.exception.ApiException;
import com.quanly.api.repository.CustomerOrderRepository;
import com.quanly.api.repository.OrderDetailRepository;
import com.quanly.api.repository.OrderStatusHistoryRepository;

/** Chi DOC: tuyet doi khong thay doi don hang hay kho o day. */
@Service
public class OrderQueryService {

    private static final Set<String> STATUSES = Set.of(
            "DRAFT", "CONFIRMED", "SHIPPING", "COMPLETED", "CANCELLED");

    private static final LocalDateTime MIN_TIME = LocalDateTime.of(2000, 1, 1, 0, 0);
    private static final LocalDateTime MAX_TIME = LocalDateTime.of(2100, 1, 1, 0, 0);

    private static final int DEFAULT_LIMIT = 50;
    private static final int MAX_LIMIT = 200;

    private final CustomerOrderRepository orderRepository;
    private final OrderDetailRepository detailRepository;
    private final OrderStatusHistoryRepository historyRepository;

    public OrderQueryService(CustomerOrderRepository orderRepository,
                             OrderDetailRepository detailRepository,
                             OrderStatusHistoryRepository historyRepository) {
        this.orderRepository = orderRepository;
        this.detailRepository = detailRepository;
        this.historyRepository = historyRepository;
    }

    @Transactional(readOnly = true)
    public List<OrderSummaryResponse> search(String keywordText, String statusText,
                                             String customerIdText, String fromText,
                                             String toText, String limitText) {
        String keyword = cleanKeyword(keywordText);
        String status = parseStatus(statusText);
        long customerId = parseId(customerIdText, "customerId");
        LocalDate fromDate = parseDate(fromText, "from");
        LocalDate toDate = parseDate(toText, "to");
        int limit = parseLimit(limitText);

        if (fromDate != null && toDate != null && fromDate.isAfter(toDate)) {
            throw new ApiException(400, "INVALID_DATE_RANGE",
                    "Ngày bắt đầu (from) không được sau ngày kết thúc (to)");
        }
        LocalDateTime fromTime = fromDate == null ? MIN_TIME : fromDate.atStartOfDay();
        LocalDateTime toTime = toDate == null ? MAX_TIME : toDate.plusDays(1).atStartOfDay();

        return orderRepository.search(keyword, status, customerId, fromTime, toTime,
                        PageRequest.of(0, limit))
                .stream().map(OrderSummaryResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public OrderResponse get(String idText) {
        long id = parseOrderId(idText);
        CustomerOrder order = orderRepository.findById(id)
                .orElseThrow(() -> new ApiException(404, "ORDER_NOT_FOUND", "Không tìm thấy đơn hàng"));
        List<OrderDetail> details = detailRepository.findByOrderIdOrderByIdAsc(id);
        List<OrderStatusHistory> history = historyRepository.findByOrderIdOrderByIdAsc(id);
        return OrderResponse.from(order, details, history);
    }

    @Transactional(readOnly = true)
    public List<OrderResponse.History> history(String idText) {
        long id = parseOrderId(idText);
        if (!orderRepository.existsById(id)) {
            throw new ApiException(404, "ORDER_NOT_FOUND", "Không tìm thấy đơn hàng");
        }
        return historyRepository.findByOrderIdOrderByIdAsc(id).stream()
                .map(h -> new OrderResponse.History(
                        h.getId(),
                        h.getFromStatus(),
                        h.getToStatus(),
                        h.getChangedBy().getId(),
                        h.getChangedBy().getUsername(),
                        h.getNote(),
                        h.getCreatedAt()))
                .toList();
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

    private static String parseStatus(String text) {
        if (text == null || text.isBlank()) {
            return "";
        }
        String status = text.trim().toUpperCase();
        if (!STATUSES.contains(status)) {
            throw new ApiException(400, "INVALID_STATUS",
                    "Trạng thái không hợp lệ, chỉ nhận DRAFT, CONFIRMED, SHIPPING, COMPLETED, CANCELLED");
        }
        return status;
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

    private static long parseOrderId(String text) {
        long id = parseId(text, "id");
        if (id == 0L) {
            throw new ApiException(400, "INVALID_PARAM", "Mã đơn hàng phải là số nguyên dương");
        }
        return id;
    }

    private static LocalDate parseDate(String text, String name) {
        if (text == null || text.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(text.trim());
        } catch (DateTimeParseException e) {
            throw new ApiException(400, "INVALID_DATE",
                    "Ngày " + name + " không hợp lệ, dùng định dạng yyyy-MM-dd (ví dụ 2026-11-05)");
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