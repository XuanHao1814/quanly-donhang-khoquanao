package com.quanly.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record OrderCancelRequest(
        @NotBlank(message = "Vui lòng nhập lý do hủy đơn")
        @Size(max = 240, message = "Lý do hủy tối đa 240 ký tự")
        String reason) {
}