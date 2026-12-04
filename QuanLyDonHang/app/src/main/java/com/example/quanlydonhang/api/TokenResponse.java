package com.example.quanlydonhang.api;

/** Ket qua dang nhap va lam moi token (TokenResponse cua may chu). */
public class TokenResponse {

    private String accessToken;
    private String tokenType;
    private long expiresInSeconds;
    private String refreshToken;
    private UserInfo user;

    public String getAccessToken() {
        return accessToken;
    }

    public String getTokenType() {
        return tokenType;
    }

    public long getExpiresInSeconds() {
        return expiresInSeconds;
    }

    public String getRefreshToken() {
        return refreshToken;
    }

    public UserInfo getUser() {
        return user;
    }
}