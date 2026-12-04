package com.example.quanlydonhang;

import android.app.Application;
import android.content.Intent;
import android.widget.Toast;

import com.example.quanlydonhang.api.SessionManager;

public class QuanLyApp extends Application {

    @Override
    public void onCreate() {
        super.onCreate();

        // Khi phiên hết hạn ở bất kỳ màn hình nào: báo và quay về Đăng nhập
        SessionManager.setOnSessionExpired(() -> {
            Toast.makeText(this, R.string.login_session_expired, Toast.LENGTH_LONG).show();
            Intent intent = new Intent(this, LoginActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
        });
    }
}