package com.quanly.api.service;

import java.util.Locale;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


import com.quanly.api.dto.MovementResponse;
import com.quanly.api.entity.CustomerOrder;
import com.quanly.api.entity.ProductVariant;
import com.quanly.api.entity.StockMovement;
import com.quanly.api.entity.User;
import com.quanly.api.exception.ApiException;
import com.quanly.api.repository.ProductVariantRepository;
import com.quanly.api.repository.StockMovementRepository;
import com.quanly.api.repository.UserRepository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

/**
 * Moi thay doi ton kho di qua day. Moi ham public la MOT transaction:
 * khoa dong bien the -> kiem tra -> cap nhat ton kho -> ghi lich su.
 * Neu co loi o bat ky buoc nao, MySQL hoan tac tat ca.
 */
@Service
public class StockService {

    public static final String TYPE_IMPORT = "IMPORT";
    public static final String TYPE_EXPORT_MANUAL = "EXPORT_MANUAL";
    public static final String TYPE_ADJUSTMENT = "ADJUSTMENT";
    public static final String TYPE_EXPORT_ORDER = "EXPORT_ORDER";
    public static final String TYPE_RETURN_ORDER = "RETURN_ORDER";

    private static final int MAX_STOCK = 1_000_000;

    private final ProductVariantRepository variantRepository;
    private final StockMovementRepository movementRepository;
    private final UserRepository userRepository;

    @PersistenceContext
    private EntityManager entityManager;

    public StockService(ProductVariantRepository variantRepository,
                        StockMovementRepository movementRepository,
                        UserRepository userRepository) {
        this.variantRepository = variantRepository;
        this.movementRepository = movementRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public MovementResponse importStock(Long userId, Long variantId, int quantity, String note) {
        ProductVariant variant = lockVariant(variantId);
        User user = findUser(userId);
        return record(user, null, variant, TYPE_IMPORT, quantity, note);
    }

    @Transactional
    public MovementResponse exportStock(Long userId, Long variantId, int quantity, String note) {
        ProductVariant variant = lockVariant(variantId);
        User user = findUser(userId);
        return record(user, null, variant, TYPE_EXPORT_MANUAL, -quantity, note);
    }

    @Transactional
    public MovementResponse adjustStock(Long userId, Long variantId, int newQuantity,
                                        String reason, String note) {
        String code = reason == null ? "" : reason.trim().toUpperCase(Locale.ROOT);
        String label = switch (code) {
            case "STOCKTAKE" -> "Kiểm kê";
            case "DAMAGED" -> "Hàng hỏng";
            case "LOST" -> "Mất hàng";
            case "OTHER" -> "Khác";
            default -> throw new ApiException(400, "INVALID_REASON",
                    "Lý do không hợp lệ. Chọn: STOCKTAKE, DAMAGED, LOST hoặc OTHER");
        };
        String cleanedNote = cleanNote(note);
        if ("OTHER".equals(code) && cleanedNote == null) {
            throw new ApiException(400, "NOTE_REQUIRED",
                    "Chọn lý do Khác thì phải nhập ghi chú");
        }
        String fullNote = cleanedNote == null ? label : label + ": " + cleanedNote;

        ProductVariant variant = lockVariant(variantId);
        User user = findUser(userId);
        int delta = newQuantity - variant.getStockQuantity();
        if (delta == 0) {
            throw new ApiException(400, "NO_CHANGE",
                    "Số lượng mới bằng tồn kho hiện tại (" + newQuantity + "), không cần điều chỉnh");
        }
        if (delta > 0 && ("DAMAGED".equals(code) || "LOST".equals(code))) {
            throw new ApiException(400, "REASON_MISMATCH",
                    "Lý do hàng hỏng hoặc mất hàng chỉ dùng để giảm tồn kho");
        }
        return record(user, null, variant, TYPE_ADJUSTMENT, delta, fullNote);
    }

    /**
     * Tru kho cho don hang. Bat buoc goi trong transaction dang mo
     * (cua OrderStatusService) va variant da duoc khoa bang lockVariant.
     */
    @Transactional
    public void deductForOrder(User user, CustomerOrder order, ProductVariant lockedVariant,
                               int quantity, String note) {
        record(user, order, lockedVariant, TYPE_EXPORT_ORDER, -quantity, note);
    }

    /** Hoan kho khi huy don (dung o buoc 7). */
    @Transactional
    public void returnForOrder(User user, CustomerOrder order, ProductVariant lockedVariant,
                               int quantity, String note) {
        record(user, order, lockedVariant, TYPE_RETURN_ORDER, quantity, note);
    }

    public ProductVariant lockVariant(Long variantId) {
        return variantRepository.findByIdForUpdate(variantId)
                .orElseThrow(() -> new ApiException(400, "INVALID_VARIANT", "Biến thể không tồn tại"));
    }

    private User findUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(401, "UNAUTHORIZED",
                        "Bạn cần đăng nhập để thực hiện thao tác này"));
    }

    private MovementResponse record(User user, CustomerOrder order, ProductVariant variant,
                                    String type, int delta, String note) {
        int before = variant.getStockQuantity();
        long afterLong = (long) before + delta;
        if (afterLong < 0) {
            throw new ApiException(409, "INSUFFICIENT_STOCK",
                    "Không đủ tồn kho: hiện còn " + before + ", cần xuất " + (-delta));
        }
        if (afterLong > MAX_STOCK) {
            throw new ApiException(409, "STOCK_LIMIT_EXCEEDED",
                    "Tồn kho sau khi thay đổi vượt giới hạn " + MAX_STOCK);
        }
        int after = (int) afterLong;

        int updated = variantRepository.updateStock(variant.getId(), before, after);
        if (updated != 1) {
            throw new ApiException(409, "STOCK_CONFLICT",
                    "Tồn kho vừa bị thay đổi bởi thao tác khác, vui lòng thử lại");
        }

        StockMovement movement = new StockMovement();
        movement.setVariant(variant);
        movement.setOrder(order);
        movement.setMovementType(type);
        movement.setQuantityChange(delta);
        movement.setQuantityBefore(before);
        movement.setQuantityAfter(after);
        movement.setNote(cleanNote(note));
        movement.setCreatedBy(user);
        movementRepository.save(movement);

        // Ghi xuong MySQL ngay trong transaction, roi doc lai dong vua ghi
        // de lay created_at do database tu dien (khong dung refresh vi
        // StockMovement la entity chi-doc).
        entityManager.flush();
        Long movementId = movement.getId();
        entityManager.detach(movement);
        StockMovement saved = movementRepository.findById(movementId)
                .orElseThrow(() -> new ApiException(500, "MOVEMENT_NOT_FOUND",
                        "Không đọc lại được dòng lịch sử vừa ghi"));
        return MovementResponse.from(saved);
    }

    private static String cleanNote(String note) {
        if (note == null || note.isBlank()) {
            return null;
        }
        return note.trim();
    }
}