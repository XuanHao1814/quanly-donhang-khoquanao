package com.example.quanlydonhang.api;

import android.os.Handler;
import android.os.Looper;

/**
 * Giu phien dang nhap CHI TRONG BO NHO (khong ghi ra dia). Dong han ung dung thi mat phien
 * va phai dang nhap lai. Khong bao gio ghi token hoac mat khau ra Logcat.
 */
public final class SessionManager {

    /** Duoc goi (tren luong giao dien) khi phien bi het han va khong lam moi duoc. */
    public interface OnSessionExpired {
        void onExpired();
    }

    /** Khoa dung chung: tai mot thoi diem chi mot luong duoc lam moi token (token xoay vong). */
    public static final Object REFRESH_LOCK = new Object();

    private static volatile String accessToken;
    private static volatile String refreshToken;
    private static volatile UserInfo user;
    private static volatile OnSessionExpired expiredListener;

    private SessionManager() {
    }

    public static void setSession(TokenResponse response) {
        accessToken = response.getAccessToken();
        refreshToken = response.getRefreshToken();
        user = response.getUser();
    }

    /** Cap nhat token moi sau khi lam moi (giu nguoi dung cu neu may chu khong tra ve). */
    public static void updateTokens(TokenResponse response) {
        accessToken = response.getAccessToken();
        refreshToken = response.getRefreshToken();
        if (response.getUser() != null) {
            user = response.getUser();
        }
    }

    public static boolean isLoggedIn() {
        return accessToken != null && refreshToken != null && user != null;
    }

    public static String getAccessToken() {
        return accessToken;
    }

    public static String getRefreshToken() {
        return refreshToken;
    }

    public static UserInfo getUser() {
        return user;
    }

    public static void clear() {
        accessToken = null;
        refreshToken = null;
        user = null;
    }

    public static void setOnSessionExpired(OnSessionExpired listener) {
        expiredListener = listener;
    }

    /** Xoa phien va bao cho ung dung biet (chi bao mot lan neu dang co phien). */
    public static void expire() {
        boolean hadSession = isLoggedIn();
        clear();
        final OnSessionExpired listener = expiredListener;
        if (hadSession && listener != null) {
            new Handler(Looper.getMainLooper()).post(() -> listener.onExpired());
        }
    }
}