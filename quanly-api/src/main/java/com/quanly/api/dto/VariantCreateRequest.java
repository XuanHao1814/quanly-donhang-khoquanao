package com.quanly.api.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record VariantCreateRequest(
        @NotNull(message = "Vui lòng chọn sản phẩm")
        @Positive(message = "Sản phẩm không hợp lệ")
        Long productId,

        @NotBlank(message = "Vui lòng nhập SKU")
        @Pattern(regexp = "^[A-Za-z0-9._-]{1,50}$",
                message = "SKU gồm 1-50 ký tự: chữ không dấu, số, dấu chấm, gạch dưới, gạch ngang")
        String sku,

        @NotBlank(message = "Vui lòng nhập màu sắc")
        @Size(max = 30, message = "Màu sắc tối đa 30 ký tự")
        String color,

        @NotBlank(message = "Vui lòng nhập kích cỡ")
        @Size(max = 20, message = "Kích cỡ tối đa 20 ký tự")
        String size,

        @NotNull(message = "Vui lòng nhập giá bán")
        @DecimalMin(value = "1", message = "Giá bán phải lớn hơn 0")
        @Digits(integer = 12, fraction = 0, message = "Giá phải là số nguyên đồng, tối đa 12 chữ số")
        BigDecimal price,

        @DecimalMin(value = "0", message = "Giá nhập không được âm")
        @Digits(integer = 12, fraction = 0, message = "Giá phải là số nguyên đồng, tối đa 12 chữ số")
        BigDecimal costPrice,

        @Min(value = 0, message = "Ngưỡng cảnh báo không được âm")
        @Max(value = 100000, message = "Ngưỡng cảnh báo quá lớn")
        Integer lowStockThreshold) {
}