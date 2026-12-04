package com.quanly.api.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record StockExportRequest(
        @NotNull(message = "Vui lòng chọn biến thể")
        @Positive(message = "Biến thể không hợp lệ")
        Long variantId,

        @NotNull(message = "Vui lòng nhập số lượng")
        @Min(value = 1, message = "Số lượng phải từ 1 đến 100000")
        @Max(value = 100000, message = "Số lượng phải từ 1 đến 100000")
        Integer quantity,

        @NotBlank(message = "Vui lòng nhập lý do xuất kho")
        @Size(max = 255, message = "Lý do tối đa 255 ký tự")
        String note) {
}