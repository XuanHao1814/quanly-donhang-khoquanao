package com.quanly.api.service;

import java.nio.charset.StandardCharsets;

import com.quanly.api.exception.ApiException;

public final class PasswordPolicy {

    public static final int MAX_BYTES = 72;

    private PasswordPolicy() {
    }

    public static int utf8Length(String value) {
        return value == null ? 0 : value.getBytes(StandardCharsets.UTF_8).length;
    }

    /** Nem ApiException 400 neu mat khau khong dat. */
    public static void check(String password, String username) {
        if (password == null || password.length() < 12) {
            throw weak("Mật khẩu phải có ít nhất 12 ký tự");
        }
        if (utf8Length(password) > MAX_BYTES) {
            throw weak("Mật khẩu quá dài (tối đa 72 byte)");
        }
        boolean hasLetter = password.chars().anyMatch(Character::isLetter);
        boolean hasDigit = password.chars().anyMatch(Character::isDigit);
        if (!hasLetter || !hasDigit) {
            throw weak("Mật khẩu phải có cả chữ và số");
        }
        if (username != null && password.equalsIgnoreCase(username)) {
            throw weak("Mật khẩu không được trùng tên đăng nhập");
        }
    }

    private static ApiException weak(String message) {
        return new ApiException(400, "WEAK_PASSWORD", message);
    }
}