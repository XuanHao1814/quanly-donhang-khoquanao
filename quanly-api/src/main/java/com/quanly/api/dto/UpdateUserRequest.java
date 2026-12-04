package com.quanly.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateUserRequest(
        @NotBlank(message = "Vui lòng nhập họ tên")
        @Size(max = 100, message = "Họ tên quá dài")
        String fullName,

        @Size(max = 20, message = "Số điện thoại quá dài")
        String phone) {
}