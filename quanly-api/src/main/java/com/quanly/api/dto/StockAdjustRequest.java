package com.quanly.api.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * Dieu chinh ton kho ve so thuc te.
 * reason: STOCKTAKE (kiem ke), DAMAGED (hang hong), LOST (mat hang) hoac OTHER (khac).
 * note toi da 200 ky tu de khi ghep voi ten ly do van vua cot note 255 ky tu.
 */
public record StockAdjustRequest(
        @NotNull(message = "Vui lòng chọn biến thể")
        @Positive(message = "Biến thể không hợp lệ")
        Long variantId,

        @NotNull(message = "Vui lòng nhập số lượng mới")
        @Min(value = 0, message = "Số lượng mới không được âm")
        @Max(value = 1000000, message = "Số lượng mới quá lớn (tối đa 1000000)")
        Integer newQuantity,

        @NotBlank(message = "Vui lòng chọn lý do điều chỉnh")
        String reason,

        @Size(max = 200, message = "Ghi chú tối đa 200 ký tự")
        String note) {
}