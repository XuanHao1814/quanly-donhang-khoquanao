package com.example.quanlydonhang.api;

import com.example.quanlydonhang.BuildConfig;

/**
 * Cau hinh dia chi API. Gia tri lay tu BuildConfig.BASE_URL (khai bao trong
 * app/build.gradle.kts), dia chi phai ket thuc bang dau gach cheo (yeu cau cua Retrofit).
 *

 */
public final class ApiConfig {

    public static final String BASE_URL = BuildConfig.BASE_URL;

    private ApiConfig() {
    }
}