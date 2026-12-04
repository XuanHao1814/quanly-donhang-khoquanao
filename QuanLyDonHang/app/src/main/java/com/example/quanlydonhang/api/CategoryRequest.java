package com.example.quanlydonhang.api;

/** Du lieu gui len khi them hoac sua danh muc. */
public class CategoryRequest {

    private final String name;
    private final String description;

    public CategoryRequest(String name, String description) {
        this.name = name;
        this.description = description;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }
}