package com.example.quanlydonhang.api;

/** Du lieu gui len de them hoac sua san pham (POST va PUT /api/products). */
public class ProductRequest {

    private final long categoryId;
    private final String name;
    private final String description;

    public ProductRequest(long categoryId, String name, String description) {
        this.categoryId = categoryId;
        this.name = name;
        this.description = description;
    }

    public long getCategoryId() {
        return categoryId;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }
}