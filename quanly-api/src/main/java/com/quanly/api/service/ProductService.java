package com.quanly.api.service;

import java.util.ArrayList;
import java.util.List;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.quanly.api.dto.DeleteResponse;
import com.quanly.api.dto.ProductResponse;
import com.quanly.api.entity.Category;
import com.quanly.api.entity.Product;
import com.quanly.api.entity.ProductVariant;
import com.quanly.api.exception.ApiException;
import com.quanly.api.repository.CategoryRepository;
import com.quanly.api.repository.OrderDetailRepository;
import com.quanly.api.repository.ProductRepository;
import com.quanly.api.repository.ProductVariantRepository;
import com.quanly.api.repository.StockMovementRepository;

@Service
public class ProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final ProductVariantRepository variantRepository;
    private final OrderDetailRepository orderDetailRepository;
    private final StockMovementRepository stockMovementRepository;

    public ProductService(ProductRepository productRepository,
                          CategoryRepository categoryRepository,
                          ProductVariantRepository variantRepository,
                          OrderDetailRepository orderDetailRepository,
                          StockMovementRepository stockMovementRepository) {
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
        this.variantRepository = variantRepository;
        this.orderDetailRepository = orderDetailRepository;
        this.stockMovementRepository = stockMovementRepository;
    }

    /** keyword rong = khong loc ten; categoryId null = moi danh muc; active null = tat ca. */
    @Transactional(readOnly = true)
    public List<ProductResponse> list(String keyword, Long categoryId, Boolean active) {
        String key = keyword == null ? "" : keyword.trim();
        long category = categoryId == null ? 0L : categoryId;
        int activeMode = active == null ? 0 : (active ? 1 : 2);
        return productRepository.search(key, category, activeMode).stream()
                .map(ProductResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public ProductResponse get(Long id) {
        return ProductResponse.from(findOrThrow(id));
    }

    @Transactional
    public ProductResponse create(Long categoryId, String name, String description) {
        Category category = findCategoryOrThrow(categoryId);
        if (!Boolean.TRUE.equals(category.getActive())) {
            throw categoryInactive();
        }
        String cleanName = name.trim();
        if (productRepository.existsByCategoryIdAndName(categoryId, cleanName)) {
            throw nameExists();
        }

        Product product = new Product();
        product.setCategory(category);
        product.setName(cleanName);
        product.setDescription(cleanDescription(description));
        product.setActive(Boolean.TRUE);
        productRepository.save(product);
        return ProductResponse.from(product);
    }

    @Transactional
    public ProductResponse update(Long id, Long categoryId, String name, String description) {
        Product product = findOrThrow(id);
        Category category = findCategoryOrThrow(categoryId);

        boolean categoryChanged = !category.getId().equals(product.getCategory().getId());
        if (categoryChanged && !Boolean.TRUE.equals(category.getActive())) {
            throw categoryInactive();
        }
        String cleanName = name.trim();
        if (productRepository.existsByCategoryIdAndNameAndIdNot(categoryId, cleanName, id)) {
            throw nameExists();
        }

        product.setCategory(category);
        product.setName(cleanName);
        product.setDescription(cleanDescription(description));
        productRepository.save(product);
        return ProductResponse.from(product);
    }

    @Transactional
    public ProductResponse setActive(Long id, boolean active) {
        Product product = findOrThrow(id);
        if (active && !Boolean.TRUE.equals(product.getCategory().getActive())) {
            throw categoryInactive();
        }
        if (!Boolean.valueOf(active).equals(product.getActive())) {
            product.setActive(active);
            productRepository.save(product);
        }
        return ProductResponse.from(product);
    }

    /**
     * Xoa han san pham (chi OWNER, kiem o controller). Chi xoa khi MOI bien the cua no CHUA TUNG co
     * dong kho va CHUA TUNG nam trong don hang nao, va khong con ton. Khi do xoa luon cac bien the do
     * va san pham trong MOT giao dich. Nguoc lai 409, khuyen ngung kinh doanh.
     */
    @Transactional
    public DeleteResponse delete(Long id) {
        Product product = findOrThrow(id);
        String name = product.getName();

        // Khoa cac bien the theo thu tu id de khong ai nhap kho hay xac nhan don xen vao luc dang xoa.
        List<ProductVariant> variants = new ArrayList<>();
        List<Long> variantIds = variantRepository.findByProductIdOrderByColorAscSizeAsc(id).stream()
                .map(ProductVariant::getId)
                .sorted()
                .toList();
        for (Long variantId : variantIds) {
            variantRepository.findByIdForUpdate(variantId).ifPresent(variants::add);
        }

        long totalStock = 0;
        for (ProductVariant variant : variants) {
            totalStock += variant.getStockQuantity() == null ? 0 : variant.getStockQuantity();
        }
        if (totalStock > 0) {
            throw new ApiException(409, "PRODUCT_HAS_HISTORY",
                    "Sản phẩm " + name + " còn tồn " + totalStock + " cái và đã có lịch sử kho nên không xóa được. "
                            + "Hãy ngừng kinh doanh (tồn kho vẫn được giữ và theo dõi)");
        }
        for (ProductVariant variant : variants) {
            if (stockMovementRepository.existsByVariantId(variant.getId())
                    || orderDetailRepository.existsByVariantId(variant.getId())) {
                throw historyExists(name);
            }
        }

        try {
            variantRepository.deleteAll(variants);
            variantRepository.flush();
            productRepository.delete(product);
            productRepository.flush();
        } catch (DataIntegrityViolationException e) {
            // Co bien the, don hoac dong kho vua chen vao: khoa ngoai tu choi, giao dich se hoan tac.
            throw historyExists(name);
        }

        String message = variants.isEmpty()
                ? "Đã xóa sản phẩm " + name
                : "Đã xóa sản phẩm " + name + " và " + variants.size() + " biến thể chưa từng dùng";
        return new DeleteResponse("DELETED", message);
    }

    private Product findOrThrow(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ApiException(404, "PRODUCT_NOT_FOUND", "Không tìm thấy sản phẩm"));
    }

    private Category findCategoryOrThrow(Long categoryId) {
        return categoryRepository.findById(categoryId)
                .orElseThrow(() -> new ApiException(400, "INVALID_CATEGORY", "Danh mục không tồn tại"));
    }

    private static ApiException categoryInactive() {
        return new ApiException(409, "CATEGORY_INACTIVE",
                "Danh mục đã ngừng kinh doanh. Hãy mở lại danh mục trước");
    }

    private static ApiException nameExists() {
        return new ApiException(409, "PRODUCT_NAME_EXISTS",
                "Tên sản phẩm đã tồn tại trong danh mục này");
    }

    private static ApiException historyExists(String name) {
        return new ApiException(409, "PRODUCT_HAS_HISTORY",
                "Sản phẩm " + name + " có biến thể đã có lịch sử kho hoặc đơn hàng nên không xóa được, "
                        + "hãy ngừng kinh doanh");
    }

    private static String cleanDescription(String description) {
        if (description == null || description.isBlank()) {
            return null;
        }
        return description.trim();
    }
}