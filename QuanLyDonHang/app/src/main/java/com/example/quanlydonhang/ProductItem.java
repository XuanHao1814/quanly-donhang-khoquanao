package com.example.quanlydonhang;

/** Mot dong du lieu san pham (du lieu mau, sau nay lay tu API). */
public class ProductItem {

    private final long id;
    private final String name;
    private final String categoryName;
    private final String description;
    private final int variantCount;
    private final int totalStock;
    private final long minPrice;
    private final long maxPrice;
    private final boolean active;

    public ProductItem(long id, String name, String categoryName, String description,
                       int variantCount, int totalStock, long minPrice, long maxPrice,
                       boolean active) {
        this.id = id;
        this.name = name;
        this.categoryName = categoryName;
        this.description = description;
        this.variantCount = variantCount;
        this.totalStock = totalStock;
        this.minPrice = minPrice;
        this.maxPrice = maxPrice;
        this.active = active;
    }

    public long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public String getDescription() {
        return description;
    }

    public int getVariantCount() {
        return variantCount;
    }

    public int getTotalStock() {
        return totalStock;
    }

    public long getMinPrice() {
        return minPrice;
    }

    public long getMaxPrice() {
        return maxPrice;
    }

    public boolean isActive() {
        return active;
    }
}