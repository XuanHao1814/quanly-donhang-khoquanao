package com.example.quanlydonhang;

import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.view.inputmethod.EditorInfo;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.quanlydonhang.api.ApiCallback;
import com.example.quanlydonhang.api.ApiClient;
import com.example.quanlydonhang.api.LoginRequest;

import com.example.quanlydonhang.api.SessionManager;
import com.example.quanlydonhang.api.TokenResponse;
import com.example.quanlydonhang.api.UserInfo;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import retrofit2.Call;

public class LoginActivity extends AppCompatActivity {

    private TextInputLayout layoutUsername;
    private TextInputLayout layoutPassword;
    private TextInputEditText editUsername;
    private TextInputEditText editPassword;
    private MaterialButton buttonLogin;

    /** Yeu cau dang nhap dang cho ket qua (null neu khong co). */
    private Call<TokenResponse> loginCall;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Da co phien dang nhap thi vao thang Trang chu.
        if (SessionManager.isLoggedIn()) {
            openMain();
            return;
        }

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_login);

        // Chua cho cho thanh trang thai va thanh dieu huong, tranh de len noi dung.
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.login_root), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // Noi cac bien Java voi cac view trong XML bang id.
        layoutUsername = findViewById(R.id.layout_username);
        layoutPassword = findViewById(R.id.layout_password);
        editUsername = findViewById(R.id.edit_username);
        editPassword = findViewById(R.id.edit_password);
        buttonLogin = findViewById(R.id.button_login);

        // Bam nut Dang nhap.
        buttonLogin.setOnClickListener(v -> attemptLogin());

        // Bam nut "Xong" tren ban phim cung dang nhap.
        editPassword.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                attemptLogin();
                return true;
            }
            return false;
        });
    }

    private void attemptLogin() {
        if (loginCall != null) {
            return; // Dang cho ket qua cua lan bam truoc
        }

        layoutUsername.setError(null);
        layoutPassword.setError(null);

        String username = editUsername.getText() == null
                ? "" : editUsername.getText().toString().trim();
        // Mat khau chi dung de gui di, khong cat khoang trang va khong luu o dau ca.
        String password = editPassword.getText() == null
                ? "" : editPassword.getText().toString();

        boolean valid = true;
        if (username.isEmpty()) {
            layoutUsername.setError(getString(R.string.error_username_empty));
            valid = false;
        }
        if (password.isEmpty()) {
            layoutPassword.setError(getString(R.string.error_password_empty));
            valid = false;
        }
        if (!valid) {
            return;
        }

        setLoading(true);
        loginCall = ApiClient.getService().login(new LoginRequest(username, password, Build.MODEL));
        loginCall.enqueue(new ApiCallback<TokenResponse>() {
            @Override
            public void onSuccess(TokenResponse body) {
                loginCall = null;
                UserInfo user = body == null ? null : body.getUser();
                if (user == null || body.getAccessToken() == null
                        || body.getRefreshToken() == null) {
                    setLoading(false);
                    Toast.makeText(LoginActivity.this, R.string.login_bad_response,
                            Toast.LENGTH_LONG).show();
                    return;
                }

                // Nhan vien do chu cua hang tao dang nhap duoc ngay, khong bat doi mat khau.
                SessionManager.setSession(body);
                editPassword.setText(""); // xoa mat khau khoi o nhap

                String displayName = user.getFullName() == null || user.getFullName().trim().isEmpty()
                        ? user.getUsername() : user.getFullName();
                Toast.makeText(LoginActivity.this,
                        getString(R.string.toast_welcome, displayName, user.getRole()),
                        Toast.LENGTH_SHORT).show();
                openMain();
            }

            @Override
            public void onError(int httpCode, String message) {
                loginCall = null;
                setLoading(false);
                if (httpCode == 401) {
                    // Sai ten dang nhap hoac mat khau: hien duoi o mat khau.
                    layoutPassword.setError(message);
                } else {
                    Toast.makeText(LoginActivity.this, message, Toast.LENGTH_LONG).show();
                }
            }
        });
    }

    /** Khoa nut va o nhap trong luc cho may chu tra loi. */
    private void setLoading(boolean loading) {
        buttonLogin.setEnabled(!loading);
        buttonLogin.setText(loading ? R.string.login_loading : R.string.button_login);
        editUsername.setEnabled(!loading);
        editPassword.setEnabled(!loading);
    }

    private void openMain() {
        startActivity(new Intent(LoginActivity.this, MainActivity.class));
        finish(); // dong man hinh dang nhap de bam Back khong quay lai day
    }

    @Override
    protected void onDestroy() {
        // Dong man hinh (hoac xoay man hinh) thi huy yeu cau dang cho.
        if (loginCall != null) {
            loginCall.cancel();
        }
        super.onDestroy();
    }
}