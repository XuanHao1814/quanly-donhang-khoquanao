package com.quanly.api.service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.quanly.api.dto.DeleteResponse;
import com.quanly.api.dto.VariantResponse;
import com.quanly.api.entity.Product;
import com.quanly.api.entity.ProductVariant;
import com.quanly.api.exception.ApiException;
import com.quanly.api.repository.OrderDetailRepository;
import com.quanly.api.repository.ProductRepository;
import com.quanly.api.repository.ProductVariantRepository;
import com.quanly.api.repository.StockMovementRepository;

/**
 * Quan ly bien the. Lop nay KHONG BAO GIO thay doi ton kho:
 * ton kho chi thay doi qua nghiep vu kho (se lam o giai doan sau).
 */
@Service
public class VariantService {

    private static final int DEFAULT_THRESHOLD = 5;

    private final ProductVariantRepository variantRepository;
    private final ProductRepository productRepository;
    private final OrderDetailRepository orderDetailRepository;
    private final StockMovementRepository stockMovementRepository;

    public VariantService(ProductVariantRepository variantRepository,
                          ProductRepository productRepository,
                          OrderDetailRepository orderDetailRepository,
                          StockMovementRepository stockMovementRepository) {
        this.variantRepository = variantRepository;
        this.productRepository = productRepository;
        this.orderDetailRepository = orderDetailRepository;
        this.stockMovementRepository = stockMovementRepository;
    }

    @Transactional(readOnly = true)
    public List<VariantResponse> list(String keyword, Long productId, Boolean active,
                                      boolean lowStockOnly, boolean includeCost) {
        String key = keyword == null ? "" : keyword.trim();
        long product = productId == null ? 0L : productId;
        int activeMode = active == null ? 0 : (active ? 1 : 2);
        return variantRepository.search(key, product, activeMode, lowStockOnly).stream()
                .map(v -> VariantResponse.from(v, includeCost))
                .toList();
    }

    @Transactional(readOnly = true)
    public VariantResponse get(Long id, boolean includeCost) {
        return VariantResponse.from(findOrThrow(id), includeCost);
    }

    @Transactional
    public VariantResponse create(Long productId, String sku, String color, String size,
                                  BigDecimal price, BigDecimal costPrice, Integer lowStockThreshold) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ApiException(400, "INVALID_PRODUCT", "Sản phẩm không tồn tại"));
        if (!Boolean.TRUE.equals(product.getActive())) {
            throw productInactive();
        }

        String cleanSku = normalizeSku(sku);
        String cleanColor = color.trim();
        String cleanSize = size.trim();
        if (variantRepository.existsBySku(cleanSku)) {
            throw skuExists();
        }
        if (variantRepository.existsByProductIdAndColorAndSize(productId, cleanColor, cleanSize)) {
            throw variantExists();
        }

        ProductVariant variant = new ProductVariant();
        variant.setProduct(product);
        variant.setSku(cleanSku);
        variant.setColor(cleanColor);
        variant.setSize(cleanSize);
        variant.setPrice(price);
        variant.setCostPrice(costPrice);
        variant.setLowStockThreshold(lowStockThreshold == null ? DEFAULT_THRESHOLD : lowStockThreshold);
        variant.setActive(Boolean.TRUE);
        variantRepository.save(variant);
        return VariantResponse.from(variant, true);
    }

    @Transactional
    public VariantResponse update(Long id, String sku, String color, String size,
                                  BigDecimal price, BigDecimal costPrice, Integer lowStockThreshold) {
        ProductVariant variant = findOrThrow(id);

        String cleanSku = normalizeSku(sku);
        String cleanColor = color.trim();
        String cleanSize = size.trim();
        if (variantRepository.existsBySkuAndIdNot(cleanSku, id)) {
            throw skuExists();
        }
        if (variantRepository.existsByProductIdAndColorAndSizeAndIdNot(
                variant.getProduct().getId(), cleanColor, cleanSize, id)) {
            throw variantExists();
        }

        variant.setSku(cleanSku);
        variant.setColor(cleanColor);
        variant.setSize(cleanSize);
        variant.setPrice(price);
        variant.setCostPrice(costPrice);
        if (lowStockThreshold != null) {
            variant.setLowStockThreshold(lowStockThreshold);
        }
        variantRepository.save(variant);
        return VariantResponse.from(variant, true);
    }

    @Transactional
    public VariantResponse setActive(Long id, boolean active) {
        ProductVariant variant = findOrThrow(id);
        if (active && !Boolean.TRUE.equals(variant.getProduct().getActive())) {
            throw productInactive();
        }
        if (!Boolean.valueOf(active).equals(variant.getActive())) {
            variant.setActive(active);
            variantRepository.save(variant);
        }
        return VariantResponse.from(variant, true);
    }

    /**
     * Xoa han bien the (chi OWNER, kiem o controller). Chi xoa khi bien the CHUA TUNG co dong kho
     * va CHUA TUNG nam trong don hang nao. Con ton kho hoac da co lich su thi 409, khuyen ngung kinh doanh.
     * Khoa dong bien the trong luc kiem tra va xoa (giong nhap kho va xac nhan don).
     */
    @Transactional
    public DeleteResponse delete(Long id) {
        ProductVariant variant = variantRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ApiException(404, "VARIANT_NOT_FOUND", "Không tìm thấy biến thể"));
        String sku = variant.getSku();
        int stock = variant.getStockQuantity() == null ? 0 : variant.getStockQuantity();

        if (stock > 0) {
            throw new ApiException(409, "VARIANT_HAS_HISTORY",
                    "Biến thể " + sku + " còn tồn " + stock + " cái và đã có lịch sử kho nên không xóa được. "
                            + "Hãy ngừng kinh doanh (tồn kho vẫn được giữ và theo dõi)");
        }
        if (stockMovementRepository.existsByVariantId(id) || orderDetailRepository.existsByVariantId(id)) {
            throw historyExists(sku);
        }

        try {
            variantRepository.delete(variant);
            variantRepository.flush();
        } catch (DataIntegrityViolationException e) {
            // Co don hoac dong kho vua chen vao: khoa ngoai cua MySQL tu choi, doi thanh 409.
            throw historyExists(sku);
        }
        return new DeleteResponse("DELETED", "Đã xóa biến thể " + sku);
    }

    private ProductVariant findOrThrow(Long id) {
        return variantRepository.findById(id)
                .orElseThrow(() -> new ApiException(404, "VARIANT_NOT_FOUND", "Không tìm thấy biến thể"));
    }

    private static String normalizeSku(String sku) {
        return sku.trim().toUpperCase(Locale.ROOT);
    }

    private static ApiException productInactive() {
        return new ApiException(409, "PRODUCT_INACTIVE",
                "Sản phẩm đã ngừng kinh doanh. Hãy mở lại sản phẩm trước");
    }

    private static ApiException skuExists() {
        return new ApiException(409, "SKU_EXISTS", "Mã SKU đã tồn tại");
    }

    private static ApiException variantExists() {
        return new ApiException(409, "VARIANT_EXISTS",
                "Sản phẩm này đã có biến thể cùng màu sắc và kích cỡ");
    }

    private static ApiException historyExists(String sku) {
        return new ApiException(409, "VARIANT_HAS_HISTORY",
                "Biến thể " + sku + " đã có lịch sử kho hoặc đơn hàng nên không xóa được, "
                        + "hãy ngừng kinh doanh");
    }
}