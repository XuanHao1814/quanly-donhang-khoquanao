package com.example.quanlydonhang.api;

import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public final class ApiClient {

    private static ApiService authService;   // có gắn token và tự làm mới
    private static ApiService plainService;  // không gắn token (dùng cho refresh)

    private ApiClient() {
    }

    /** Dùng cho hầu hết các lời gọi. */
    public static synchronized ApiService getService() {
        if (authService == null) {
            OkHttpClient client = baseBuilder()
                    .addInterceptor(new AuthInterceptor())
                    .authenticator(new TokenAuthenticator())
                    .addInterceptor(logging())
                    .build();
            authService = build(client);
        }
        return authService;
    }

    /** Không gắn token, không tự làm mới. Chỉ dùng bên trong TokenAuthenticator. */
    public static synchronized ApiService getPlainService() {
        if (plainService == null) {
            OkHttpClient client = baseBuilder()
                    .addInterceptor(logging())
                    .build();
            plainService = build(client);
        }
        return plainService;
    }

    private static OkHttpClient.Builder baseBuilder() {
        return new OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(20, TimeUnit.SECONDS)
                .writeTimeout(20, TimeUnit.SECONDS);
    }

    private static HttpLoggingInterceptor logging() {
        // BASIC: chỉ ghi dòng yêu cầu và mã kết quả, KHÔNG ghi body/header
        // nên mật khẩu và token không bao giờ vào Logcat.
        HttpLoggingInterceptor logging = new HttpLoggingInterceptor();
        logging.setLevel(HttpLoggingInterceptor.Level.BASIC);
        return logging;
    }

    private static ApiService build(OkHttpClient client) {
        return new Retrofit.Builder()
                .baseUrl(ApiConfig.BASE_URL)
                .client(client)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(ApiService.class);
    }
}