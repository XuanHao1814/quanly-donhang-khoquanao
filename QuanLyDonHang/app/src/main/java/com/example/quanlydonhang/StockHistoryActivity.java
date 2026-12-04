package com.example.quanlydonhang;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.quanlydonhang.api.ApiCallback;
import com.example.quanlydonhang.api.ApiClient;
import com.example.quanlydonhang.api.MovementResponse;
import com.example.quanlydonhang.api.SessionManager;
import com.example.quanlydonhang.api.UserInfo;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.tabs.TabLayout;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

import retrofit2.Call;

/** Man hinh lich su kho (chi OWNER): ai nhap, ai ban, ai dieu chinh, luc nao. */
public class StockHistoryActivity extends AppCompatActivity {

    private static final int LIMIT = 200; // gioi han toi da cua may chu

    // Thu tu trung voi cac tab loai: Tat ca, Nhap hang, Ban hang, Hoan kho, Dieu chinh, Xuat tay.
    private static final String[] TYPE_CODES = {
            null, "IMPORT", "EXPORT_ORDER", "RETURN_ORDER", "ADJUSTMENT", "EXPORT_MANUAL"};

    private TabLayout tabPeriod;
    private TabLayout tabType;
    private TextView textSummary;
    private TextView textEmpty;
    private StockMovementAdapter adapter;
    private Call<List<MovementResponse>> loadCall;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_stock_history);

        // Thanh tieu de nam duoi thanh trang thai.
        final MaterialToolbar toolbar = findViewById(R.id.toolbar);
        final int toolbarTop = toolbar.getPaddingTop();
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.history_root), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, 0, bars.right, bars.bottom);
            toolbar.setPadding(toolbar.getPaddingLeft(), toolbarTop + bars.top,
                    toolbar.getPaddingRight(), toolbar.getPaddingBottom());
            return insets;
        });
        toolbar.setNavigationOnClickListener(v -> finish());

        // Chi OWNER xem duoc (viec chan that su nam o may chu).
        UserInfo user = SessionManager.getUser();
        boolean isOwner = user != null && "OWNER".equals(user.getRole());
        if (!isOwner) {
            Toast.makeText(this, R.string.history_owner_only, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        tabPeriod = findViewById(R.id.tab_period);
        tabType = findViewById(R.id.tab_type);
        textSummary = findViewById(R.id.text_summary);
        textEmpty = findViewById(R.id.text_empty);

        RecyclerView recycler = findViewById(R.id.recycler_history);
        recycler.setLayoutManager(new LinearLayoutManager(this));
        adapter = new StockMovementAdapter();
        recycler.setAdapter(adapter);

        // Mac dinh xem 7 ngay qua, tat ca cac loai.
        TabLayout.Tab weekTab = tabPeriod.getTabAt(1);
        if (weekTab != null) {
            weekTab.select();
        }

        TabLayout.OnTabSelectedListener reloadOnSelect = new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                loadData();
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {
            }

            @Override
            public void onTabReselected(TabLayout.Tab tab) {
            }
        };
        tabPeriod.addOnTabSelectedListener(reloadOnSelect);
        tabType.addOnTabSelectedListener(reloadOnSelect);

        loadData();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (loadCall != null) {
            loadCall.cancel();
        }
    }

    /** Ngay theo may dien thoai, dang yyyy-MM-dd, lech offsetDays ngay so voi hom nay. */
    private static String dateText(int offsetDays) {
        Calendar calendar = Calendar.getInstance();
        calendar.add(Calendar.DAY_OF_YEAR, offsetDays);
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(calendar.getTime());
    }

    /** Tai lich su theo tab thoi gian va tab loai dang chon. */
    private void loadData() {
        if (loadCall != null) {
            loadCall.cancel();
        }
        textSummary.setText(R.string.history_loading);
        textEmpty.setVisibility(View.GONE);

        String from = null;
        String to = null;
        int period = tabPeriod.getSelectedTabPosition();
        if (period == 0) { // Hom nay
            from = dateText(0);
            to = dateText(0);
        } else if (period == 1) { // 7 ngay qua (gom ca hom nay)
            from = dateText(-6);
            to = dateText(0);
        }

        int typeIndex = Math.max(tabType.getSelectedTabPosition(), 0);
        String type = TYPE_CODES[typeIndex];

        loadCall = ApiClient.getService().stockMovements(null, type, from, to,
                String.valueOf(LIMIT));
        loadCall.enqueue(new ApiCallback<List<MovementResponse>>() {
            @Override
            public void onSuccess(List<MovementResponse> body) {
                adapter.setItems(body);
                int count = body == null ? 0 : body.size();
                if (count >= LIMIT) {
                    textSummary.setText(getString(R.string.history_summary_limit, count, LIMIT));
                } else {
                    textSummary.setText(getString(R.string.history_summary, count));
                }
                textEmpty.setText(R.string.history_empty);
                textEmpty.setVisibility(count == 0 ? View.VISIBLE : View.GONE);
            }

            @Override
            public void onError(int httpCode, String message) {
                adapter.setItems(null);
                textSummary.setText(R.string.history_load_failed);
                textEmpty.setText(message);
                textEmpty.setVisibility(View.VISIBLE);
                Toast.makeText(StockHistoryActivity.this, message, Toast.LENGTH_LONG).show();
            }
        });
    }
}