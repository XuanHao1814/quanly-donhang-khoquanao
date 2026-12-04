package com.example.quanlydonhang.api;

import java.io.IOException;

import okhttp3.Authenticator;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.Route;

/**
 * OkHttp gọi lớp này khi nhận 401. Làm mới token tuần tự (synchronized) rồi gửi lại.
 */
public class TokenAuthenticator implements Authenticator {

    @Override
    public Request authenticate(Route route, Response response) throws IOException {
        // Yêu cầu bị 401 không hề gửi token (ví dụ đăng nhập sai) -> không làm gì
        String sentHeader = response.request().header("Authorization");
        if (sentHeader == null) {
            return null;
        }
        // Đã thử gửi lại một lần mà vẫn 401 -> bỏ cuộc, tránh lặp vô hạn
        if (responseCount(response) >= 2) {
            return null;
        }

        synchronized (SessionManager.REFRESH_LOCK) {
            String currentAccess = SessionManager.getAccessToken();
            String refreshToken = SessionManager.getRefreshToken();
            if (currentAccess == null || refreshToken == null) {
                return null; // đã đăng xuất hoặc hết phiên
            }

            // Một yêu cầu khác đã làm mới xong trong lúc ta chờ khóa -> dùng token mới
            if (!sentHeader.equals("Bearer " + currentAccess)) {
                return response.request().newBuilder()
                        .header("Authorization", "Bearer " + currentAccess)
                        .build();
            }

            // Tự gọi refresh bằng service KHÔNG gắn token (tránh vòng lặp)
            retrofit2.Response<TokenResponse> refreshResponse =
                    ApiClient.getPlainService()
                            .refresh(new RefreshRequest(refreshToken))
                            .execute();

            if (refreshResponse.isSuccessful() && refreshResponse.body() != null) {
                SessionManager.updateTokens(refreshResponse.body());
                String newAccess = SessionManager.getAccessToken();
                return response.request().newBuilder()
                        .header("Authorization", "Bearer " + newAccess)
                        .build();
            }

            if (refreshResponse.code() == 401) {
                // Refresh token không còn hợp lệ -> hết phiên
                SessionManager.expire();
            }
            return null;
        }
    }

    private int responseCount(Response response) {
        int count = 1;
        while ((response = response.priorResponse()) != null) {
            count++;
        }
        return count;
    }
}