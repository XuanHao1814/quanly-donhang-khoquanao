package com.example.quanlydonhang.api;

/** Noi dung gui len POST /api/auth/refresh va /api/auth/logout. */
public class RefreshRequest {

    private final String refreshToken;

    public RefreshRequest(String refreshToken) {
        this.refreshToken = refreshToken;
    }
}