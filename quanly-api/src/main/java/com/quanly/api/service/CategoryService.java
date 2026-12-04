package com.quanly.api.service;

import java.util.List;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.quanly.api.dto.CategoryResponse;
import com.quanly.api.dto.DeleteResponse;
import com.quanly.api.entity.Category;
import com.quanly.api.exception.ApiException;
import com.quanly.api.repository.CategoryRepository;
import com.quanly.api.repository.ProductRepository;

@Service
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;

    public CategoryService(CategoryRepository categoryRepository,
                           ProductRepository productRepository) {
        this.categoryRepository = categoryRepository;
        this.productRepository = productRepository;
    }

    /** keyword rong = khong loc theo ten; active null = tat ca trang thai. */
    @Transactional(readOnly = true)
    public List<CategoryResponse> list(String keyword, Boolean active) {
        String key = keyword == null ? "" : keyword.trim();
        List<Category> found = active == null
                ? categoryRepository.findByNameContainingIgnoreCaseOrderByNameAsc(key)
                : categoryRepository.findByActiveAndNameContainingIgnoreCaseOrderByNameAsc(active, key);
        return found.stream().map(CategoryResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public CategoryResponse get(Long id) {
        return CategoryResponse.from(findOrThrow(id));
    }

    @Transactional
    public CategoryResponse create(String name, String description) {
        String cleanName = name.trim();
        if (categoryRepository.existsByName(cleanName)) {
            throw nameExists();
        }
        Category category = new Category();
        category.setName(cleanName);
        category.setDescription(cleanDescription(description));
        category.setActive(Boolean.TRUE);
        categoryRepository.save(category);
        return CategoryResponse.from(category);
    }

    @Transactional
    public CategoryResponse update(Long id, String name, String description) {
        Category category = findOrThrow(id);
        String cleanName = name.trim();
        if (categoryRepository.existsByNameAndIdNot(cleanName, id)) {
            throw nameExists();
        }
        category.setName(cleanName);
        category.setDescription(cleanDescription(description));
        categoryRepository.save(category);
        return CategoryResponse.from(category);
    }

    @Transactional
    public CategoryResponse setActive(Long id, boolean active) {
        Category category = findOrThrow(id);
        if (!Boolean.valueOf(active).equals(category.getActive())) {
            category.setActive(active);
            categoryRepository.save(category);
        }
        return CategoryResponse.from(category);
    }

    /**
     * Xoa han danh muc (chi OWNER, kiem o controller). Chi xoa khi danh muc KHONG con san pham nao
     * (ke ca san pham da ngung kinh doanh). Con san pham thi 409, khuyen ngung kinh doanh danh muc.
     */
    @Transactional
    public DeleteResponse delete(Long id) {
        Category category = categoryRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ApiException(404, "CATEGORY_NOT_FOUND", "Không tìm thấy danh mục"));
        String name = category.getName();

        long productCount = productRepository.countByCategoryId(id);
        if (productCount > 0) {
            throw new ApiException(409, "CATEGORY_HAS_PRODUCTS",
                    "Danh mục " + name + " còn " + productCount + " sản phẩm nên không xóa được. "
                            + "Hãy ngừng kinh doanh danh mục, hoặc chuyển hay xóa các sản phẩm trước");
        }

        try {
            categoryRepository.delete(category);
            categoryRepository.flush();
        } catch (DataIntegrityViolationException e) {
            // Co san pham vua chen vao: khoa ngoai tu choi, giao dich se hoan tac.
            throw new ApiException(409, "CATEGORY_HAS_PRODUCTS",
                    "Danh mục " + name + " vừa có sản phẩm nên không xóa được. "
                            + "Hãy ngừng kinh doanh danh mục");
        }
        return new DeleteResponse("DELETED", "Đã xóa danh mục " + name);
    }

    private Category findOrThrow(Long id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new ApiException(404, "CATEGORY_NOT_FOUND", "Không tìm thấy danh mục"));
    }

    private static ApiException nameExists() {
        return new ApiException(409, "CATEGORY_NAME_EXISTS", "Tên danh mục đã tồn tại");
    }

    private static String cleanDescription(String description) {
        if (description == null || description.isBlank()) {
            return null;
        }
        return description.trim();
    }
}