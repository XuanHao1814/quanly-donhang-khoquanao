package com.quanly.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateUserRequest(
        @NotBlank(message = "Vui lòng nhập tên đăng nhập")
        @Size(max = 50, message = "Tên đăng nhập quá dài")
        String username,

        @NotBlank(message = "Vui lòng nhập mật khẩu")
        @Size(max = 200, message = "Mật khẩu quá dài")
        String password,

        @NotBlank(message = "Vui lòng nhập họ tên")
        @Size(max = 100, message = "Họ tên quá dài")
        String fullName,

        @Size(max = 20, message = "Số điện thoại quá dài")
        String phone) {
}