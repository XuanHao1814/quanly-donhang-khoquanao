package com.quanly.api.dto;

import jakarta.validation.constraints.NotNull;

public record UpdateStatusRequest(
        @NotNull(message = "Vui lòng cho biết khóa hay mở tài khoản (active: true hoặc false)")
        Boolean active) {
}