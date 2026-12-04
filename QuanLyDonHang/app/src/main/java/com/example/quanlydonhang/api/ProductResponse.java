package com.example.quanlydonhang.api;

import com.example.quanlydonhang.ProductItem;

/** San pham do may chu tra ve (GET /api/products). Khong co so bien the, ton kho, gia. */
public class ProductResponse {

    private long id;
    private long categoryId;
    private String categoryName;
    private String name;
    private String description;
    private boolean active;

    public long getId() {
        return id;
    }

    public long getCategoryId() {
        return categoryId;
    }

    public String getCategoryName() {
        return categoryName == null ? "" : categoryName;
    }

    public String getName() {
        return name == null ? "" : name;
    }

    public String getDescription() {
        return description == null ? "" : description;
    }

    public boolean isActive() {
        return active;
    }

    /** Doi sang ProductItem; cac so thong ke se do man hinh danh sach tinh tu bien the. */
    public ProductItem toItem(int variantCount, int totalStock, long minPrice, long maxPrice) {
        return new ProductItem(id, getName(), getCategoryName(), getDescription(),
                variantCount, totalStock, minPrice, maxPrice, active);
    }
}