package com.quanly.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record ProductRequest(
        @NotNull(message = "Vui lòng chọn danh mục")
        @Positive(message = "Danh mục không hợp lệ")
        Long categoryId,

        @NotBlank(message = "Vui lòng nhập tên sản phẩm")
        @Size(max = 150, message = "Tên sản phẩm tối đa 150 ký tự")
        String name,

        @Size(max = 2000, message = "Mô tả tối đa 2000 ký tự")
        String description) {
}