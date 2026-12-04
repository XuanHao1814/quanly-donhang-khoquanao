package com.quanly.api.dto;

import jakarta.validation.constraints.Size;

public record OrderActionRequest(
        @Size(max = 255, message = "Ghi chú tối đa 255 ký tự") String note) {
}