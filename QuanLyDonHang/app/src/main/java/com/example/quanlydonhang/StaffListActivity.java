package com.example.quanlydonhang;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.quanlydonhang.api.ApiCallback;
import com.example.quanlydonhang.api.ApiClient;
import com.example.quanlydonhang.api.MessageResponse;
import com.example.quanlydonhang.api.StaffCreateRequest;
import com.example.quanlydonhang.api.StaffResetRequest;
import com.example.quanlydonhang.api.StaffResponse;
import com.example.quanlydonhang.api.StatusRequest;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

import retrofit2.Call;

public class StaffListActivity extends AppCompatActivity {

    private static final int MAX_FULLNAME = 100;
    private static final int MIN_PASSWORD = 12;
    private static final int MAX_PASSWORD_BYTES = 72; // gioi han thuc cua BCrypt
    private static final Pattern USERNAME_PATTERN = Pattern.compile("[A-Za-z0-9._-]{3,50}");

    private RecyclerView recycler;
    private TextView textCount;
    private StaffAdapter adapter;
    private Call<List<StaffResponse>> listCall;
    private boolean hasData = false;
    private boolean actionBusy = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_staff_list);

        // Thanh tieu de nam duoi thanh trang thai.
        final MaterialToolbar toolbar = findViewById(R.id.toolbar);
        final int toolbarTop = toolbar.getPaddingTop();
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.staff_root), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, 0, bars.right, bars.bottom);
            toolbar.setPadding(toolbar.getPaddingLeft(), toolbarTop + bars.top,
                    toolbar.getPaddingRight(), toolbar.getPaddingBottom());
            return insets;
        });
        toolbar.setNavigationOnClickListener(v -> finish());

        // Chi OWNER duoc quan ly tai khoan (viec chan that su nam o may chu).
        boolean isOwner = "OWNER".equals(getIntent().getStringExtra("role"));
        if (!isOwner) {
            Toast.makeText(this, R.string.staff_owner_only, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        textCount = findViewById(R.id.text_count);
        recycler = findViewById(R.id.recycler_staff);
        recycler.setLayoutManager(new LinearLayoutManager(this));

        adapter = new StaffAdapter(new ArrayList<StaffItem>(), new StaffAdapter.Listener() {
            @Override
            public void onToggleActive(StaffItem item) {
                if (actionBusy) {
                    return;
                }
                if (item.isActive()) {
                    confirmLock(item);
                } else {
                    setActive(item, true);
                }
            }

            @Override
            public void onResetPassword(StaffItem item) {
                if (!actionBusy) {
                    showResetDialog(item);
                }
            }
        });
        recycler.setAdapter(adapter);

        findViewById(R.id.fab_add_staff).setOnClickListener(v -> {
            if (!actionBusy) {
                showAddDialog();
            }
        });

        loadStaff();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (listCall != null) {
            listCall.cancel();
        }
        // Cac lenh ghi (tao, khoa, dat lai mat khau) da gui thi de may chu hoan tat, khong huy.
    }

    // ---------------------------------------------------------------- DANH SACH

    /** Tai (hoac tai lai) danh sach tai khoan tu may chu. */
    private void loadStaff() {
        if (listCall != null) {
            listCall.cancel();
        }
        if (!hasData) {
            textCount.setText(R.string.staff_loading);
        }
        listCall = ApiClient.getService().users();
        listCall.enqueue(new ApiCallback<List<StaffResponse>>() {
            @Override
            public void onSuccess(List<StaffResponse> body) {
                List<StaffItem> items = new ArrayList<>();
                if (body != null) {
                    for (StaffResponse user : body) {
                        items.add(user.toItem());
                    }
                }
                hasData = true;
                adapter.setItems(items);
                textCount.setText(getString(R.string.staff_count, items.size()));
            }

            @Override
            public void onError(int httpCode, String message) {
                if (!hasData) {
                    textCount.setText(getString(R.string.staff_load_error, message));
                } else {
                    Toast.makeText(StaffListActivity.this,
                            getString(R.string.staff_load_error, message),
                            Toast.LENGTH_LONG).show();
                }
            }
        });
    }

    private void showError(String message) {
        if (isDestroyed()) {
            return;
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.staff_error_title)
                .setMessage(message)
                .setPositiveButton(R.string.staff_ok, null)
                .show();
    }

    // ---------------------------------------------------------------- KHOA / MO KHOA

    /** Hoi lai truoc khi khoa tai khoan. */
    private void confirmLock(StaffItem item) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.staff_lock_title)
                .setMessage(getString(R.string.staff_lock_message, item.getUsername()))
                .setPositiveButton(R.string.button_staff_lock,
                        (dialog, which) -> setActive(item, false))
                .setNegativeButton(R.string.button_cancel_variant, null)
                .show();
    }

    /** Khoa (active = false) hoac mo khoa (active = true) bang PATCH. */
    private void setActive(StaffItem item, boolean active) {
        if (actionBusy) {
            return;
        }
        actionBusy = true;
        ApiClient.getService().setUserStatus(item.getId(), new StatusRequest(active))
                .enqueue(new ApiCallback<StaffResponse>() {
                    @Override
                    public void onSuccess(StaffResponse body) {
                        actionBusy = false;
                        Toast.makeText(getApplicationContext(),
                                getString(active ? R.string.staff_toast_unlocked
                                        : R.string.staff_toast_locked, item.getUsername()),
                                Toast.LENGTH_SHORT).show();
                        if (!isDestroyed()) {
                            loadStaff();
                        }
                    }

                    @Override
                    public void onError(int httpCode, String message) {
                        actionBusy = false;
                        if (isDestroyed()) {
                            return;
                        }
                        if (httpCode == 404) {
                            Toast.makeText(StaffListActivity.this, message,
                                    Toast.LENGTH_LONG).show();
                            loadStaff();
                            return;
                        }
                        showError(message);
                    }
                });
    }

    // ---------------------------------------------------------------- MAT KHAU

    private static String read(TextInputEditText edit) {
        return edit.getText() == null ? "" : edit.getText().toString();
    }

    /**
     * Kiem tra mat khau theo luat cua may chu. Tra ve ma chuoi loi, hoac 0 neu hop le.
     * Mat khau khong duoc cat khoang trang va khong duoc luu lai.
     */
    private static int passwordError(String password, String username) {
        if (password.isEmpty()) {
            return R.string.staff_error_password_empty;
        }
        if (password.length() < MIN_PASSWORD) {
            return R.string.staff_error_password_short;
        }
        if (password.getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES) {
            return R.string.staff_error_password_long;
        }
        boolean hasLetter = false;
        boolean hasDigit = false;
        for (int i = 0; i < password.length(); i++) {
            char c = password.charAt(i);
            if (Character.isLetter(c)) {
                hasLetter = true;
            }
            if (Character.isDigit(c)) {
                hasDigit = true;
            }
        }
        if (!hasLetter || !hasDigit) {
            return R.string.staff_error_password_letter_digit;
        }
        if (password.equalsIgnoreCase(username)) {
            return R.string.staff_error_password_same_username;
        }
        return 0;
    }

    /** Khoa hoac mo cac nut cua hop thoai khi dang gui. */
    private static void setDialogBusy(AlertDialog dialog, boolean busy, int normalTextRes) {
        Button positive = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
        positive.setEnabled(!busy);
        positive.setText(busy ? R.string.staff_saving : normalTextRes);
        dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setEnabled(!busy);
        dialog.setCancelable(!busy);
    }

    // ---------------------------------------------------------------- THEM NHAN VIEN

    /** Hop thoai them nhan vien. */
    private void showAddDialog() {
        final View form = getLayoutInflater().inflate(R.layout.dialog_add_staff, null);
        final TextInputLayout layoutUsername = form.findViewById(R.id.layout_staff_username);
        final TextInputLayout layoutFullName = form.findViewById(R.id.layout_staff_fullname);
        final TextInputLayout layoutPassword = form.findViewById(R.id.layout_staff_password);
        final TextInputLayout layoutConfirm = form.findViewById(R.id.layout_staff_password_confirm);
        final TextInputEditText editUsername = form.findViewById(R.id.edit_staff_username);
        final TextInputEditText editFullName = form.findViewById(R.id.edit_staff_fullname);
        final TextInputEditText editPassword = form.findViewById(R.id.edit_staff_password);
        final TextInputEditText editConfirm = form.findViewById(R.id.edit_staff_password_confirm);

        final AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.staff_add_title)
                .setView(form)
                .setPositiveButton(R.string.button_staff_save, null) // gan lai ben duoi
                .setNegativeButton(R.string.button_cancel_variant, null)
                .create();
        dialog.show();

        // Gan lai nut de khi du lieu sai thi hop thoai khong tu dong dong.
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            layoutUsername.setError(null);
            layoutFullName.setError(null);
            layoutPassword.setError(null);
            layoutConfirm.setError(null);

            final String username = read(editUsername).trim();
            final String fullName = read(editFullName).trim();
            final String password = read(editPassword);
            final String confirm = read(editConfirm);

            boolean valid = true;

            if (username.isEmpty()) {
                layoutUsername.setError(getString(R.string.staff_error_username_empty));
                valid = false;
            } else if (!USERNAME_PATTERN.matcher(username).matches()) {
                layoutUsername.setError(getString(R.string.staff_error_username_format));
                valid = false;
            }

            if (fullName.isEmpty()) {
                layoutFullName.setError(getString(R.string.staff_error_fullname_empty));
                valid = false;
            } else if (fullName.length() > MAX_FULLNAME) {
                layoutFullName.setError(getString(R.string.staff_error_fullname_long));
                valid = false;
            }

            int passwordError = passwordError(password, username);
            if (passwordError != 0) {
                layoutPassword.setError(getString(passwordError));
                valid = false;
            } else if (!password.equals(confirm)) {
                layoutConfirm.setError(getString(R.string.staff_error_password_mismatch));
                valid = false;
            }

            if (!valid) {
                return;
            }

            // Mat khau chi duoc gui di mot lan, ung dung khong luu o dau ca.
            setDialogBusy(dialog, true, R.string.button_staff_save);
            ApiClient.getService()
                    .createUser(new StaffCreateRequest(username, password, fullName, null))
                    .enqueue(new ApiCallback<StaffResponse>() {
                        @Override
                        public void onSuccess(StaffResponse body) {
                            Toast.makeText(getApplicationContext(),
                                    getString(R.string.staff_toast_added, username),
                                    Toast.LENGTH_SHORT).show();
                            if (!isDestroyed()) {
                                dialog.dismiss();
                                loadStaff();
                            }
                        }

                        @Override
                        public void onError(int httpCode, String message) {
                            if (isDestroyed()) {
                                return;
                            }
                            setDialogBusy(dialog, false, R.string.button_staff_save);
                            if (httpCode == 409 || message.contains("Tên đăng nhập")) {
                                layoutUsername.setError(message);
                            } else if (message.contains("Mật khẩu")) {
                                layoutPassword.setError(message);
                            } else {
                                Toast.makeText(StaffListActivity.this, message,
                                        Toast.LENGTH_LONG).show();
                            }
                        }
                    });
        });
    }

    // ---------------------------------------------------------------- DAT LAI MAT KHAU

    /** Hop thoai dat lai mat khau cho mot nhan vien. */
    private void showResetDialog(StaffItem item) {
        final View form = getLayoutInflater().inflate(R.layout.dialog_reset_password, null);
        final TextInputLayout layoutPassword = form.findViewById(R.id.layout_reset_password);
        final TextInputLayout layoutConfirm = form.findViewById(R.id.layout_reset_confirm);
        final TextInputEditText editPassword = form.findViewById(R.id.edit_reset_password);
        final TextInputEditText editConfirm = form.findViewById(R.id.edit_reset_confirm);
        ((TextView) form.findViewById(R.id.text_reset_user)).setText(
                getString(R.string.staff_reset_user, item.getUsername()));

        final AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.staff_reset_title)
                .setView(form)
                .setPositiveButton(R.string.button_staff_reset_save, null) // gan lai ben duoi
                .setNegativeButton(R.string.button_cancel_variant, null)
                .create();
        dialog.show();

        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            layoutPassword.setError(null);
            layoutConfirm.setError(null);

            String password = read(editPassword);
            String confirm = read(editConfirm);

            int passwordError = passwordError(password, item.getUsername());
            if (passwordError != 0) {
                layoutPassword.setError(getString(passwordError));
                return;
            }
            if (!password.equals(confirm)) {
                layoutConfirm.setError(getString(R.string.staff_error_password_mismatch));
                return;
            }

            // Mat khau chi duoc gui di mot lan, ung dung khong luu o dau ca.
            setDialogBusy(dialog, true, R.string.button_staff_reset_save);
            ApiClient.getService()
                    .resetUserPassword(item.getId(), new StaffResetRequest(password))
                    .enqueue(new ApiCallback<MessageResponse>() {
                        @Override
                        public void onSuccess(MessageResponse body) {
                            Toast.makeText(getApplicationContext(),
                                    getString(R.string.staff_toast_reset, item.getUsername()),
                                    Toast.LENGTH_LONG).show();
                            if (!isDestroyed()) {
                                dialog.dismiss();
                                loadStaff();
                            }
                        }

                        @Override
                        public void onError(int httpCode, String message) {
                            if (isDestroyed()) {
                                return;
                            }
                            if (httpCode == 404) {
                                Toast.makeText(StaffListActivity.this, message,
                                        Toast.LENGTH_LONG).show();
                                dialog.dismiss();
                                loadStaff();
                                return;
                            }
                            setDialogBusy(dialog, false, R.string.button_staff_reset_save);
                            if (message.contains("Mật khẩu")) {
                                layoutPassword.setError(message);
                            } else {
                                Toast.makeText(StaffListActivity.this, message,
                                        Toast.LENGTH_LONG).show();
                            }
                        }
                    });
        });
    }
}