package com.quanly.api.dto;

public record TokenResponse(
        String accessToken,
        String tokenType,
        long expiresInSeconds,
        String refreshToken,
        UserInfoResponse user) {
}