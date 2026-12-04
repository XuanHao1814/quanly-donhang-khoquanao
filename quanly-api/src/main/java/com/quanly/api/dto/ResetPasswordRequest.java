package com.quanly.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ResetPasswordRequest(
        @NotBlank(message = "Vui lòng nhập mật khẩu mới")
        @Size(max = 200, message = "Mật khẩu mới quá dài")
        String newPassword) {
}