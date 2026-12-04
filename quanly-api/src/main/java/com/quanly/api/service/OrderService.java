package com.quanly.api.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.quanly.api.dto.OrderCreateRequest;
import com.quanly.api.dto.OrderResponse;
import com.quanly.api.entity.Customer;
import com.quanly.api.entity.CustomerOrder;
import com.quanly.api.entity.OrderDetail;
import com.quanly.api.entity.OrderStatusHistory;
import com.quanly.api.entity.ProductVariant;
import com.quanly.api.entity.User;
import com.quanly.api.exception.ApiException;
import com.quanly.api.repository.CustomerOrderRepository;
import com.quanly.api.repository.CustomerRepository;
import com.quanly.api.repository.OrderDetailRepository;
import com.quanly.api.repository.OrderStatusHistoryRepository;
import com.quanly.api.repository.ProductVariantRepository;
import com.quanly.api.repository.UserRepository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

@Service
public class OrderService {

    public static final String STATUS_DRAFT = "DRAFT";

    private static final DateTimeFormatter CODE_DATE = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final CustomerOrderRepository orderRepository;
    private final OrderDetailRepository detailRepository;
    private final OrderStatusHistoryRepository historyRepository;
    private final CustomerRepository customerRepository;
    private final ProductVariantRepository variantRepository;
    private final UserRepository userRepository;

    @PersistenceContext
    private EntityManager entityManager;

    public OrderService(CustomerOrderRepository orderRepository,
                        OrderDetailRepository detailRepository,
                        OrderStatusHistoryRepository historyRepository,
                        CustomerRepository customerRepository,
                        ProductVariantRepository variantRepository,
                        UserRepository userRepository) {
        this.orderRepository = orderRepository;
        this.detailRepository = detailRepository;
        this.historyRepository = historyRepository;
        this.customerRepository = customerRepository;
        this.variantRepository = variantRepository;
        this.userRepository = userRepository;
    }

    /** Noi dung don da kiem tra va tinh tien xong, san sang ghi. */
    private record Prepared(Customer customer,
                            List<OrderDetail> details,
                            BigDecimal subtotal,
                            BigDecimal discount,
                            BigDecimal shippingFee,
                            BigDecimal total,
                            String receiverName,
                            String receiverPhone,
                            String address,
                            String note) {
    }

    /**
     * Tao don nhap: don + cac dong chi tiet + dong lich su dau tien trong MOT transaction.
     * Khong tru kho o buoc nay.
     */
    @Transactional
    public OrderResponse create(Long userId, OrderCreateRequest request) {
        User user = findUser(userId);
        Prepared prepared = prepare(request);

        CustomerOrder order = new CustomerOrder();
        order.setOrderCode("TMP" + UUID.randomUUID().toString().replace("-", "").substring(0, 20));
        order.setCreatedBy(user);
        order.setStatus(STATUS_DRAFT);
        order.setStockDeducted(false);
        applyContent(order, prepared);
        orderRepository.save(order);
        entityManager.flush();

        order.setOrderCode(String.format("DH%s-%06d", LocalDate.now().format(CODE_DATE), order.getId()));

        for (OrderDetail detail : prepared.details()) {
            detail.setOrder(order);
            detailRepository.save(detail);
        }

        OrderStatusHistory history = new OrderStatusHistory();
        history.setOrder(order);
        history.setFromStatus(null);
        history.setToStatus(STATUS_DRAFT);
        history.setChangedBy(user);
        history.setNote("Tạo đơn nháp");
        historyRepository.save(history);

        // Ghi xuong MySQL, xoa bo nho dem, doc lai de lay cac gia tri MySQL tu dien
        // (created_at, line_total...).
        entityManager.flush();
        Long orderId = order.getId();
        entityManager.clear();
        return buildResponse(orderId);
    }

    /**
     * Sua don nhap: thay the toan bo noi dung. Khoa dong don, chi cho sua khi con DRAFT.
     * Khong dong den kho.
     */
    @Transactional
    public OrderResponse update(Long userId, String idText, OrderCreateRequest request) {
        long id = parseOrderId(idText);
        findUser(userId);

        CustomerOrder order = orderRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ApiException(404, "ORDER_NOT_FOUND", "Không tìm thấy đơn hàng"));
        if (!STATUS_DRAFT.equals(order.getStatus())) {
            throw new ApiException(409, "ORDER_NOT_EDITABLE",
                    "Chỉ sửa được đơn nháp (DRAFT), đơn này đang ở trạng thái " + order.getStatus());
        }

        // Kiem tra va tinh tien truoc, de neu loi thi chua dong den du lieu nao.
        Prepared prepared = prepare(request);

        // Xoa dong cu, GHI XUONG MySQL ngay, roi moi them dong moi
        // (neu khong, Hibernate them truoc khi xoa va vi pham rang buoc duy nhat
        // (order_id, variant_id) khi dong moi dung lai bien the cu).
        List<OrderDetail> oldDetails = detailRepository.findByOrderIdOrderByIdAsc(id);
        detailRepository.deleteAll(oldDetails);
        entityManager.flush();

        applyContent(order, prepared);
        for (OrderDetail detail : prepared.details()) {
            detail.setOrder(order);
            detailRepository.save(detail);
        }

        entityManager.flush();
        entityManager.clear();
        return buildResponse(id);
    }

    // ---------- Kiem tra va tinh tien (dung chung cho tao va sua) ----------

    private Prepared prepare(OrderCreateRequest request) {
        Customer customer = customerRepository.findById(request.customerId())
                .filter(found -> !found.isDeleted())
                .orElseThrow(() -> new ApiException(400, "INVALID_CUSTOMER",
                        "Khách hàng không tồn tại hoặc đã bị xóa"));

        // 1. Khong cho trung bien the trong mot don.
        Set<Long> variantIds = new LinkedHashSet<>();
        for (OrderCreateRequest.Item item : request.items()) {
            if (!variantIds.add(item.variantId())) {
                throw new ApiException(400, "DUPLICATE_VARIANT",
                        "Biến thể số " + item.variantId() + " xuất hiện nhiều lần, hãy gộp thành một dòng");
            }
        }

        Map<Long, ProductVariant> variants = new HashMap<>();
        for (ProductVariant variant : variantRepository.findAllById(variantIds)) {
            variants.put(variant.getId(), variant);
        }

        // 2. Kiem tra tung dong va tinh tien tren may chu.
        List<OrderDetail> details = new ArrayList<>();
        BigDecimal subtotal = BigDecimal.ZERO;
        for (OrderCreateRequest.Item item : request.items()) {
            ProductVariant variant = variants.get(item.variantId());
            if (variant == null) {
                throw new ApiException(400, "INVALID_VARIANT",
                        "Biến thể số " + item.variantId() + " không tồn tại");
            }
            if (!Boolean.TRUE.equals(variant.getActive())
                    || !Boolean.TRUE.equals(variant.getProduct().getActive())) {
                throw new ApiException(400, "VARIANT_INACTIVE",
                        "Biến thể " + variant.getSku() + " đã ngừng kinh doanh");
            }
            int quantity = item.quantity();
            if (variant.getStockQuantity() < quantity) {
                throw new ApiException(409, "INSUFFICIENT_STOCK",
                        "Không đủ tồn kho cho " + variant.getSku()
                                + ": hiện còn " + variant.getStockQuantity() + ", cần " + quantity);
            }

            BigDecimal unitPrice = variant.getPrice();

            OrderDetail detail = new OrderDetail();
            detail.setVariant(variant);
            detail.setSku(variant.getSku());
            detail.setProductName(variant.getProduct().getName());
            detail.setColor(variant.getColor());
            detail.setSize(variant.getSize());
            detail.setQuantity(quantity);
            detail.setUnitPrice(unitPrice);
            details.add(detail);

            subtotal = subtotal.add(unitPrice.multiply(BigDecimal.valueOf(quantity)));
        }

        BigDecimal shippingFee = BigDecimal.valueOf(request.shippingFee() == null ? 0L : request.shippingFee());
        BigDecimal discount = BigDecimal.valueOf(request.discountAmount() == null ? 0L : request.discountAmount());
        if (discount.compareTo(subtotal) > 0) {
            throw new ApiException(400, "INVALID_DISCOUNT",
                    "Giảm giá (" + discount.toPlainString() + ") không được lớn hơn tiền hàng ("
                            + subtotal.toPlainString() + ")");
        }
        BigDecimal total = subtotal.subtract(discount).add(shippingFee);

        // 3. Nguoi nhan, dia chi: lay tu ho so khach neu khong gui.
        String receiverName = firstNotBlank(request.receiverName(), customer.getFullName());
        String receiverPhone = firstNotBlank(request.receiverPhone(), customer.getPhone());
        String address = firstNotBlank(request.shippingAddress(), customer.getAddress());
        if (address == null) {
            throw new ApiException(400, "MISSING_ADDRESS",
                    "Vui lòng nhập địa chỉ giao hàng (khách hàng này chưa có địa chỉ)");
        }

        return new Prepared(customer, details, subtotal, discount, shippingFee, total,
                receiverName, receiverPhone, address, cleanNote(request.note()));
    }

    private static void applyContent(CustomerOrder order, Prepared prepared) {
        order.setCustomer(prepared.customer());
        order.setReceiverName(prepared.receiverName());
        order.setReceiverPhone(prepared.receiverPhone());
        order.setShippingAddress(prepared.address());
        order.setSubtotal(prepared.subtotal());
        order.setDiscountAmount(prepared.discount());
        order.setShippingFee(prepared.shippingFee());
        order.setTotalAmount(prepared.total());
        order.setNote(prepared.note());
    }

    private User findUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(401, "UNAUTHORIZED",
                        "Bạn cần đăng nhập để thực hiện thao tác này"));
    }

    private OrderResponse buildResponse(Long orderId) {
        CustomerOrder order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ApiException(404, "ORDER_NOT_FOUND", "Không tìm thấy đơn hàng"));
        List<OrderDetail> details = detailRepository.findByOrderIdOrderByIdAsc(orderId);
        List<OrderStatusHistory> history = historyRepository.findByOrderIdOrderByIdAsc(orderId);
        return OrderResponse.from(order, details, history);
    }

    private static long parseOrderId(String text) {
        try {
            long value = Long.parseLong(text == null ? "" : text.trim());
            if (value <= 0) {
                throw new NumberFormatException();
            }
            return value;
        } catch (NumberFormatException e) {
            throw new ApiException(400, "INVALID_PARAM", "Mã đơn hàng phải là số nguyên dương");
        }
    }

    private static String firstNotBlank(String preferred, String fallback) {
        if (preferred != null && !preferred.isBlank()) {
            return preferred.trim();
        }
        if (fallback != null && !fallback.isBlank()) {
            return fallback.trim();
        }
        return null;
    }

    private static String cleanNote(String note) {
        if (note == null || note.isBlank()) {
            return null;
        }
        return note.trim();
    }
}