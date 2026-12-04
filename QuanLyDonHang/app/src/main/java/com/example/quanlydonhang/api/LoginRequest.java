package com.example.quanlydonhang.api;

/** Noi dung gui len POST /api/auth/login. Ten truong phai trung ten truong may chu. */
public class LoginRequest {

    private final String username;
    private final String password;
    private final String deviceName;

    public LoginRequest(String username, String password, String deviceName) {
        this.username = username;
        this.password = password;
        this.deviceName = deviceName;
    }
}