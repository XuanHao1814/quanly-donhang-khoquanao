package com.example.quanlydonhang.api;

/** Danh muc do may chu tra ve (GET /api/categories). */
public class CategoryResponse {

    private long id;
    private String name;
    private String description;
    private boolean active;

    public long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public boolean isActive() {
        return active;
    }
}