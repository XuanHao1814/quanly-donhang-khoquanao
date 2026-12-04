package com.quanly.api.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.quanly.api.dto.OrderResponse;
import com.quanly.api.entity.CustomerOrder;
import com.quanly.api.entity.OrderDetail;
import com.quanly.api.entity.OrderStatusHistory;
import com.quanly.api.entity.ProductVariant;
import com.quanly.api.entity.User;
import com.quanly.api.exception.ApiException;
import com.quanly.api.repository.CustomerOrderRepository;
import com.quanly.api.repository.OrderDetailRepository;
import com.quanly.api.repository.OrderStatusHistoryRepository;
import com.quanly.api.repository.UserRepository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

/**
 * Chuyen trang thai don hang. Thu tu khoa luon la:
 * dong don hang truoc, sau do cac bien the theo id tang dan (tranh deadlock).
 */
@Service
public class OrderStatusService {

    public static final String DRAFT = "DRAFT";
    public static final String CONFIRMED = "CONFIRMED";
    public static final String SHIPPING = "SHIPPING";
    public static final String COMPLETED = "COMPLETED";
    public static final String CANCELLED = "CANCELLED";

    private final CustomerOrderRepository orderRepository;
    private final OrderDetailRepository detailRepository;
    private final OrderStatusHistoryRepository historyRepository;
    private final UserRepository userRepository;
    private final StockService stockService;

    @PersistenceContext
    private EntityManager entityManager;

    public OrderStatusService(CustomerOrderRepository orderRepository,
                              OrderDetailRepository detailRepository,
                              OrderStatusHistoryRepository historyRepository,
                              UserRepository userRepository,
                              StockService stockService) {
        this.orderRepository = orderRepository;
        this.detailRepository = detailRepository;
        this.historyRepository = historyRepository;
        this.userRepository = userRepository;
        this.stockService = stockService;
    }

    @Transactional
    public OrderResponse confirm(Long userId, String idText, String note) {
        Long orderId = parseOrderId(idText);
        User user = findUser(userId);

        // 1. Khoa don hang
        CustomerOrder order = orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> new ApiException(404, "ORDER_NOT_FOUND", "Không tìm thấy đơn hàng"));

        // 2. Kiem tra quy trinh
        if (!DRAFT.equals(order.getStatus())) {
            throw new ApiException(409, "INVALID_TRANSITION",
                    "Chỉ xác nhận được đơn nháp (DRAFT). Đơn này đang ở trạng thái " + order.getStatus());
        }
        if (Boolean.TRUE.equals(order.getStockDeducted())) {
            throw new ApiException(409, "STOCK_ALREADY_DEDUCTED",
                    "Đơn này đã trừ kho trước đó, không được trừ lần nữa");
        }

        List<OrderDetail> details = new ArrayList<>(
                detailRepository.findByOrderIdOrderByIdAsc(orderId));
        if (details.isEmpty()) {
            throw new ApiException(400, "EMPTY_ORDER", "Đơn hàng chưa có sản phẩm nào");
        }
        // Khoa theo thu tu id bien the tang dan
        details.sort(Comparator.comparing(d -> d.getVariant().getId()));

        // 3. Khoa tung bien the va kiem tra, CHUA tru gi ca
        List<ProductVariant> locked = new ArrayList<>();
        List<String> shortages = new ArrayList<>();
        for (OrderDetail d : details) {
            ProductVariant v = stockService.lockVariant(d.getVariant().getId());
            locked.add(v);

            boolean active = Boolean.TRUE.equals(v.getActive())
                    && Boolean.TRUE.equals(v.getProduct().getActive());
            if (!active) {
                throw new ApiException(409, "VARIANT_INACTIVE",
                        "Sản phẩm " + d.getSku() + " đã ngừng bán, hãy sửa lại đơn nháp");
            }
            if (v.getPrice().compareTo(d.getUnitPrice()) != 0) {
                throw new ApiException(409, "PRICE_CHANGED",
                        "Giá của " + d.getSku() + " đã thay đổi (đơn lưu "
                                + d.getUnitPrice().toPlainString() + ", hiện tại "
                                + v.getPrice().toPlainString()
                                + "). Hãy sửa lại đơn nháp để cập nhật giá");
            }
            if (v.getStockQuantity() < d.getQuantity()) {
                shortages.add(d.getSku() + " (còn " + v.getStockQuantity()
                        + ", cần " + d.getQuantity() + ")");
            }
        }
        if (!shortages.isEmpty()) {
            throw new ApiException(409, "INSUFFICIENT_STOCK",
                    "Không đủ tồn kho: " + String.join("; ", shortages));
        }

        // 4. Tru kho tung dong (da khoa va da kiem tra)
        String moveNote = "Xuất kho cho đơn " + order.getOrderCode();
        for (int i = 0; i < details.size(); i++) {
            stockService.deductForOrder(user, order, locked.get(i),
                    details.get(i).getQuantity(), moveNote);
        }

        // 5. Doi trang thai + lich su
        order.setStatus(CONFIRMED);
        order.setStockDeducted(Boolean.TRUE);
        orderRepository.save(order);
        addHistory(order, DRAFT, CONFIRMED, user, note, "Xác nhận đơn và trừ kho");

        entityManager.flush();
        entityManager.clear();
        return buildResponse(orderId);
    }

    /** CONFIRMED -> SHIPPING. Khong thay doi kho. */
    @Transactional
    public OrderResponse ship(Long userId, String idText, String note) {
        return simpleTransition(userId, idText, note, CONFIRMED, SHIPPING,
                "Chuyển sang giao hàng", "Chỉ chuyển sang giao hàng được đơn đã xác nhận (CONFIRMED)");
    }

    /** SHIPPING -> COMPLETED. Khong thay doi kho. */
    @Transactional
    public OrderResponse complete(Long userId, String idText, String note) {
        return simpleTransition(userId, idText, note, SHIPPING, COMPLETED,
                "Giao hàng thành công", "Chỉ hoàn tất được đơn đang giao (SHIPPING)");
    }
    /**
     * Huy don tu DRAFT, CONFIRMED hoac SHIPPING.
     * Neu don da tru kho thi hoan kho dung MOT lan, trong cung transaction.
     */
    @Transactional
    public OrderResponse cancel(Long userId, String idText, String reason) {
        Long orderId = parseOrderId(idText);
        if (reason == null || reason.isBlank()) {
            throw new ApiException(400, "MISSING_REASON", "Vui lòng nhập lý do hủy đơn");
        }
        User user = findUser(userId);

        // 1. Khoa don hang: hai yeu cau huy cung luc se xep hang
        CustomerOrder order = orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> new ApiException(404, "ORDER_NOT_FOUND", "Không tìm thấy đơn hàng"));

        // 2. Kiem tra quy trinh
        String from = order.getStatus();
        if (!DRAFT.equals(from) && !CONFIRMED.equals(from) && !SHIPPING.equals(from)) {
            throw new ApiException(409, "INVALID_TRANSITION",
                    "Chỉ hủy được đơn ở trạng thái DRAFT, CONFIRMED hoặc SHIPPING. "
                            + "Đơn này đang ở trạng thái " + from);
        }

        boolean deducted = Boolean.TRUE.equals(order.getStockDeducted());
        if (DRAFT.equals(from) && deducted) {
            throw new ApiException(409, "DATA_INCONSISTENT",
                    "Đơn nháp nhưng đã ghi nhận trừ kho, dữ liệu không nhất quán");
        }
        if (!DRAFT.equals(from) && !deducted) {
            throw new ApiException(409, "STOCK_NOT_DEDUCTED",
                    "Đơn chưa được trừ kho nhưng không phải đơn nháp, dữ liệu không nhất quán");
        }

        // 3. Hoan kho (chi khi da tru kho), khoa bien the theo id tang dan
        if (deducted) {
            List<OrderDetail> details = new ArrayList<>(
                    detailRepository.findByOrderIdOrderByIdAsc(orderId));
            details.sort(Comparator.comparing(d -> d.getVariant().getId()));

            String moveNote = "Hoàn kho do hủy đơn " + order.getOrderCode();
            for (OrderDetail d : details) {
                ProductVariant v = stockService.lockVariant(d.getVariant().getId());
                stockService.returnForOrder(user, order, v, d.getQuantity(), moveNote);
            }
        }

        // 4. Doi trang thai + lich su (kem ly do)
        order.setStatus(CANCELLED);
        orderRepository.save(order);
        addHistory(order, from, CANCELLED, user, "Lý do hủy: " + reason.trim(), null);

        entityManager.flush();
        entityManager.clear();
        return buildResponse(orderId);
    }
    private OrderResponse simpleTransition(Long userId, String idText, String note,
                                           String from, String to,
                                           String defaultNote, String wrongStatusMessage) {
        Long orderId = parseOrderId(idText);
        User user = findUser(userId);

        CustomerOrder order = orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> new ApiException(404, "ORDER_NOT_FOUND", "Không tìm thấy đơn hàng"));

        if (!from.equals(order.getStatus())) {
            throw new ApiException(409, "INVALID_TRANSITION",
                    wrongStatusMessage + ". Đơn này đang ở trạng thái " + order.getStatus());
        }
        // Don da xac nhan thi bat buoc da tru kho; neu khong la du lieu hong, dung lai
        if (!Boolean.TRUE.equals(order.getStockDeducted())) {
            throw new ApiException(409, "STOCK_NOT_DEDUCTED",
                    "Đơn chưa được trừ kho nên không thể chuyển trạng thái này");
        }

        order.setStatus(to);
        orderRepository.save(order);
        addHistory(order, from, to, user, note, defaultNote);

        entityManager.flush();
        entityManager.clear();
        return buildResponse(orderId);
    }

    private void addHistory(CustomerOrder order, String from, String to,
                            User user, String note, String defaultNote) {
        OrderStatusHistory h = new OrderStatusHistory();
        h.setOrder(order);
        h.setFromStatus(from);
        h.setToStatus(to);
        h.setChangedBy(user);
        h.setNote(note == null || note.isBlank() ? defaultNote : note.trim());
        historyRepository.save(h);
    }

    private User findUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(401, "UNAUTHORIZED",
                        "Bạn cần đăng nhập để thực hiện thao tác này"));
    }

    private OrderResponse buildResponse(Long orderId) {
        CustomerOrder order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ApiException(404, "ORDER_NOT_FOUND", "Không tìm thấy đơn hàng"));
        return OrderResponse.from(order,
                detailRepository.findByOrderIdOrderByIdAsc(orderId),
                historyRepository.findByOrderIdOrderByIdAsc(orderId));
    }

    private static Long parseOrderId(String idText) {
        try {
            long id = Long.parseLong(idText == null ? "" : idText.trim());
            if (id <= 0) {
                throw new NumberFormatException();
            }
            return id;
        } catch (NumberFormatException e) {
            throw new ApiException(400, "INVALID_PARAM", "Mã đơn hàng phải là số nguyên dương");
        }
    }
}