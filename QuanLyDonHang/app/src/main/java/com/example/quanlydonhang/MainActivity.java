package com.example.quanlydonhang;

import android.content.Intent;
import android.os.Bundle;
import android.os.SystemClock;
import android.util.Log;
import android.view.View;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.quanlydonhang.api.ApiCallback;
import com.example.quanlydonhang.api.ApiClient;
import com.example.quanlydonhang.api.OverviewResponse;
import com.example.quanlydonhang.api.RefreshRequest;
import com.example.quanlydonhang.api.SessionManager;
import com.example.quanlydonhang.api.UserInfo;

import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

import retrofit2.Call;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "QuanLyApi";
    private static final NumberFormat MONEY =
            NumberFormat.getIntegerInstance(Locale.forLanguageTag("vi-VN"));

    private boolean isOwner = false;
    private long lastSessionCheck = 0;

    private TextView textStatOrders;
    private TextView textStatRevenue;
    private TextView textStatLow;
    private TextView textStatsNote;

    private Call<OverviewResponse> todayCall;
    private Call<OverviewResponse> monthCall;
    private int statsPending = 0;
    private String statsError = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Chua dang nhap (vi du ung dung bi he thong khoi phuc sau khi mat bo nho): ve man hinh Dang nhap.
        if (!SessionManager.isLoggedIn()) {
            goToLogin();
            return;
        }

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        // Phan dau (header) nam duoi thanh trang thai: cong them chieu cao thanh trang thai vao padding tren.
        final View header = findViewById(R.id.header_panel);
        final int headerTop = header.getPaddingTop();
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, 0, bars.right, bars.bottom);
            header.setPadding(header.getPaddingLeft(), headerTop + bars.top,
                    header.getPaddingRight(), header.getPaddingBottom());
            return insets;
        });

        // Lay nguoi dung that do may chu tra ve luc dang nhap.
        UserInfo user = SessionManager.getUser();
        String username = user.getFullName();
        if (username == null || username.trim().isEmpty()) {
            username = user.getUsername();
        }
        if (username == null || username.isEmpty()) {
            username = getString(R.string.home_default_name);
        }
        // Vai tro khac OWNER thi coi la nhan vien (quyen thap nhat). Viec chan that su nam o may chu.
        isOwner = "OWNER".equals(user.getRole());

        TextView textUsername = findViewById(R.id.text_username);
        TextView textRole = findViewById(R.id.text_role);
        textUsername.setText(username);
        textRole.setText(isOwner ? R.string.role_owner : R.string.role_staff);

        // Chi OWNER thay so lieu va hai muc Thong ke, Nhan vien (giong quy tac cua API).
        int ownerVisibility = isOwner ? View.VISIBLE : View.GONE;
        findViewById(R.id.stats_section).setVisibility(ownerVisibility);
        findViewById(R.id.row_owner_only).setVisibility(ownerVisibility);

        textStatOrders = findViewById(R.id.text_stat_orders);
        textStatRevenue = findViewById(R.id.text_stat_revenue);
        textStatLow = findViewById(R.id.text_stat_low);
        textStatsNote = findViewById(R.id.text_stats_note);

        // O San pham: mo man hinh Danh sach san pham, gui kem vai tro de man hinh do biet co hien nut Them hay khong.
        findViewById(R.id.tile_products).setOnClickListener(v -> {
            Intent productIntent = new Intent(MainActivity.this, ProductListActivity.class);
            productIntent.putExtra("role", isOwner ? "OWNER" : "STAFF");
            startActivity(productIntent);
        });

        // O Khach hang: mo man hinh danh sach khach hang.
        findViewById(R.id.tile_customers).setOnClickListener(v ->
                startActivity(new Intent(MainActivity.this, CustomerListActivity.class)));

        // O Don hang: mo man hinh danh sach don hang.
        findViewById(R.id.tile_orders).setOnClickListener(v ->
                startActivity(new Intent(MainActivity.this, OrderListActivity.class)));
        // O Nhap hang / Ton kho: mo man hinh ton kho.
        findViewById(R.id.tile_stock).setOnClickListener(v ->
                startActivity(new Intent(MainActivity.this, StockListActivity.class)));
        // O Thong ke: mo man hinh thong ke, gui kem vai tro (chi OWNER xem duoc).
        findViewById(R.id.tile_reports).setOnClickListener(v -> {
            Intent reportIntent = new Intent(MainActivity.this, ReportActivity.class);
            reportIntent.putExtra("role", isOwner ? "OWNER" : "STAFF");
            startActivity(reportIntent);
        });
        // O Nhan vien: mo man hinh quan ly tai khoan, gui kem vai tro (chi OWNER xem duoc).
        findViewById(R.id.tile_staff).setOnClickListener(v -> {
            Intent staffIntent = new Intent(MainActivity.this, StaffListActivity.class);
            staffIntent.putExtra("role", isOwner ? "OWNER" : "STAFF");
            startActivity(staffIntent);
        });

        // Dang xuat: bao may chu huy phien, xoa phien trong bo nho, ve man hinh Dang nhap.
        findViewById(R.id.button_logout).setOnClickListener(v -> logout());
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (todayCall != null) {
            todayCall.cancel();
        }
        if (monthCall != null) {
            monthCall.cancel();
        }
    }

    private void logout() {
        String refreshToken = SessionManager.getRefreshToken();
        if (refreshToken != null) {
            // Gui di roi khong cho ket qua. Loi mang cung khong chan viec dang xuat tai may.
            ApiClient.getService().logout(new RefreshRequest(refreshToken))
                    .enqueue(new ApiCallback<Void>() {
                        @Override
                        public void onSuccess(Void ignored) {
                        }

                        @Override
                        public void onError(int httpCode, String message) {
                            Log.w(TAG, "Dang xuat tren may chu that bai, ma " + httpCode);
                        }
                    });
        }
        SessionManager.clear();
        goToLogin();
    }

    /** Ve man hinh Dang nhap va xoa cac man hinh cu. */
    private void goToLogin() {
        Intent intent = new Intent(MainActivity.this, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!SessionManager.isLoggedIn()) {
            goToLogin();
            return;
        }

        // So lieu doi sau moi thao tac (tao don, nhap kho...), nen tai lai moi khi quay ve Trang chu.
        loadStats();

        long now = SystemClock.elapsedRealtime();
        if (lastSessionCheck != 0 && now - lastSessionCheck < 60_000) {
            return; // vua kiem tra phien trong 60 giay qua
        }
        lastSessionCheck = now;
        checkSession();
    }

    // ---------------------------------------------------------------- SO LIEU

    private static String dateText(Calendar calendar) {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(calendar.getTime());
    }

    /** Tai 3 o so lieu bang hai lan goi /api/reports/overview (hom nay va tu dau thang). */
    private void loadStats() {
        if (!isOwner) {
            return;
        }
        if (todayCall != null) {
            todayCall.cancel();
        }
        if (monthCall != null) {
            monthCall.cancel();
        }

        String today = dateText(Calendar.getInstance());
        Calendar firstDay = Calendar.getInstance();
        firstDay.set(Calendar.DAY_OF_MONTH, 1);
        String monthStart = dateText(firstDay);

        statsPending = 2;
        statsError = null;
        textStatsNote.setText(R.string.stat_note_loading);

        // Lan 1: hom nay -> so don tao hom nay va so bien the sap het hang.
        todayCall = ApiClient.getService().reportOverview(today, today);
        todayCall.enqueue(new ApiCallback<OverviewResponse>() {
            @Override
            public void onSuccess(OverviewResponse body) {
                if (body != null && body.getOrders() != null) {
                    textStatOrders.setText(String.valueOf(body.getOrders().getTotalOrders()));
                    textStatLow.setText(String.valueOf(body.getLowStockVariants()));
                }
                finishStats(null);
            }

            @Override
            public void onError(int httpCode, String message) {
                finishStats(message);
            }
        });

        // Lan 2: tu ngay 1 cua thang den hom nay -> doanh thu thang nay.
        monthCall = ApiClient.getService().reportOverview(monthStart, today);
        monthCall.enqueue(new ApiCallback<OverviewResponse>() {
            @Override
            public void onSuccess(OverviewResponse body) {
                if (body != null && body.getRevenue() != null) {
                    textStatRevenue.setText(getString(R.string.price_single,
                            MONEY.format(body.getRevenue().getRevenue())));
                }
                finishStats(null);
            }

            @Override
            public void onError(int httpCode, String message) {
                finishStats(message);
            }
        });
    }

    /** Goi sau moi lan tai xong (thanh cong hoac loi); khi ca hai xong thi ghi dong chu thich. */
    private void finishStats(String error) {
        statsPending--;
        if (error != null) {
            statsError = error;
        }
        if (statsPending > 0) {
            return;
        }
        if (statsError != null) {
            textStatsNote.setText(getString(R.string.stat_note_error, statsError));
        } else {
            String time = new SimpleDateFormat("HH:mm", Locale.US).format(new Date());
            textStatsNote.setText(getString(R.string.stat_note_updated, time));
        }
    }

    // ---------------------------------------------------------------- PHIEN

    private void checkSession() {
        ApiClient.getService().me().enqueue(new ApiCallback<UserInfo>() {
            @Override
            public void onSuccess(UserInfo body) {
                Log.d(TAG, "Phien dang nhap hop le");
            }

            @Override
            public void onError(int httpCode, String message) {
                // Neu la 401 thi TokenAuthenticator da tu xu ly het phien
                Log.w(TAG, "Kiem tra phien loi, ma " + httpCode);
            }
        });
    }
}