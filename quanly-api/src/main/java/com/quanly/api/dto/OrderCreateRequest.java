package com.quanly.api.dto;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * Android chi gui khach, cac dong hang va tuy chon. Moi tong tien (subtotal, total...)
 * neu co gui len deu bi bo qua: may chu tu tinh.
 */
public record OrderCreateRequest(
        @NotNull(message = "Vui lòng chọn khách hàng")
        @Positive(message = "Khách hàng không hợp lệ")
        Long customerId,

        @Size(max = 100, message = "Tên người nhận tối đa 100 ký tự")
        String receiverName,

        @Pattern(regexp = "^[0-9+\\-. ()]{8,20}$", message = "Số điện thoại người nhận không hợp lệ")
        String receiverPhone,

        @Size(max = 255, message = "Địa chỉ giao hàng tối đa 255 ký tự")
        String shippingAddress,

        @Min(value = 0, message = "Phí vận chuyển không được âm")
        @Max(value = 100000000, message = "Phí vận chuyển quá lớn (tối đa 100000000)")
        Long shippingFee,

        @Min(value = 0, message = "Giảm giá không được âm")
        @Max(value = 1000000000, message = "Giảm giá quá lớn (tối đa 1000000000)")
        Long discountAmount,

        @Size(max = 255, message = "Ghi chú tối đa 255 ký tự")
        String note,

        @NotEmpty(message = "Đơn hàng phải có ít nhất một sản phẩm")
        @Size(max = 50, message = "Một đơn tối đa 50 dòng sản phẩm")
        @Valid
        List<Item> items) {

    public record Item(
            @NotNull(message = "Vui lòng chọn biến thể")
            @Positive(message = "Biến thể không hợp lệ")
            Long variantId,

            @NotNull(message = "Vui lòng nhập số lượng")
            @Min(value = 1, message = "Số lượng mỗi dòng phải từ 1 đến 1000")
            @Max(value = 1000, message = "Số lượng mỗi dòng phải từ 1 đến 1000")
            Integer quantity) {
    }
}