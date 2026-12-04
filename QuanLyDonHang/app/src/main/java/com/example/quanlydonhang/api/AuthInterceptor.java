package com.example.quanlydonhang.api;

import java.io.IOException;

import okhttp3.Interceptor;
import okhttp3.Request;
import okhttp3.Response;

/**
 * Tự gắn "Authorization: Bearer <accessToken>" vào các yêu cầu cần đăng nhập.
 * Không gắn cho các đường dẫn công khai (health, login, refresh, logout) vì
 * token hết hạn gửi kèm có thể làm máy chủ trả 401 dù đường dẫn đó công khai.
 */
public class AuthInterceptor implements Interceptor {

    @Override
    public Response intercept(Chain chain) throws IOException {
        Request original = chain.request();
        String path = original.url().encodedPath();
        String token = SessionManager.getAccessToken();

        if (token == null
                || original.header("Authorization") != null
                || isPublicPath(path)) {
            return chain.proceed(original);
        }

        Request withToken = original.newBuilder()
                .header("Authorization", "Bearer " + token)
                .build();
        return chain.proceed(withToken);
    }

    private boolean isPublicPath(String path) {
        return path.equals("/api/health")
                || path.equals("/api/auth/login")
                || path.equals("/api/auth/refresh")
                || path.equals("/api/auth/logout");
    }
}