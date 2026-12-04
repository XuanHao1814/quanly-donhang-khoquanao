package com.example.quanlydonhang;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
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
import com.example.quanlydonhang.api.OrderSummaryResponse;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.textfield.TextInputEditText;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;

public class OrderListActivity extends AppCompatActivity {

    // Trang thai ung voi tung tab, theo thu tu tab trong layout. null = Tat ca.
    private static final String[] STATUS_BY_TAB = {
            null,
            OrderItem.DRAFT,
            OrderItem.CONFIRMED,
            OrderItem.SHIPPING,
            OrderItem.COMPLETED,
            OrderItem.CANCELLED
    };

    private OrderAdapter adapter;
    private RecyclerView recycler;
    private TextInputEditText editSearch;
    private TabLayout tabStatus;
    private TextView textCount;
    private TextView textEmpty;
    private Call<List<OrderSummaryResponse>> loadCall;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_order_list);

        // Thanh tieu de nam duoi thanh trang thai.
        final MaterialToolbar toolbar = findViewById(R.id.toolbar);
        final int toolbarTop = toolbar.getPaddingTop();
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.order_root), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, 0, bars.right, bars.bottom);
            toolbar.setPadding(toolbar.getPaddingLeft(), toolbarTop + bars.top,
                    toolbar.getPaddingRight(), toolbar.getPaddingBottom());
            return insets;
        });

        // Nut mui ten quay lai tren thanh tieu de.
        toolbar.setNavigationOnClickListener(v -> finish());

        editSearch = findViewById(R.id.edit_search);
        tabStatus = findViewById(R.id.tab_order_status);
        textCount = findViewById(R.id.text_count);
        textEmpty = findViewById(R.id.text_empty);

        // Nut Tao don: tam thoi chi hien thong bao (chua co man hinh tao don).
        findViewById(R.id.fab_add_order).setOnClickListener(v ->
                startActivity(new Intent(OrderListActivity.this, OrderFormActivity.class)));

        recycler = findViewById(R.id.recycler_orders);
        recycler.setLayoutManager(new LinearLayoutManager(this));

        // Go chu vao o tim kiem thi loc lai danh sach da tai.
        editSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                applyFilter();
            }
        });

        // Doi tab thi loc lai danh sach.
        tabStatus.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                applyFilter();
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {
            }

            @Override
            public void onTabReselected(TabLayout.Tab tab) {
            }
        });
    }

    /** Chay moi khi man hinh hien ra, ke ca khi quay lai tu man hinh chi tiet. */
    @Override
    protected void onResume() {
        super.onResume();
        loadOrders();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (loadCall != null) {
            loadCall.cancel();
        }
    }

    private void loadOrders() {
        if (loadCall != null) {
            loadCall.cancel();
        }
        if (adapter == null) {
            textCount.setText(R.string.orders_loading);
            textEmpty.setVisibility(View.GONE);
        }

        loadCall = ApiClient.getService().orders(null, null, null, null, null, null);
        loadCall.enqueue(new ApiCallback<List<OrderSummaryResponse>>() {
            @Override
            public void onSuccess(List<OrderSummaryResponse> body) {
                List<OrderItem> items = new ArrayList<>();
                if (body != null) {
                    for (OrderSummaryResponse r : body) {
                        items.add(r.toItem());
                    }
                }
                adapter = new OrderAdapter(items, item -> {
                    Intent intent = new Intent(OrderListActivity.this, OrderDetailActivity.class);
                    intent.putExtra(OrderDetailActivity.EXTRA_ORDER_ID, item.getId());
                    startActivity(intent);
                });
                recycler.setAdapter(adapter);
                applyFilter(); // giu nguyen tu khoa tim kiem va tab dang chon
            }

            @Override
            public void onError(int httpCode, String message) {
                textCount.setText(R.string.orders_load_failed);
                Toast.makeText(OrderListActivity.this, message, Toast.LENGTH_LONG).show();
                if (adapter == null) {
                    textEmpty.setText(message);
                    textEmpty.setVisibility(View.VISIBLE);
                }
            }
        });
    }

    private void applyFilter() {
        if (adapter == null) {
            return; // chua tai xong
        }
        String keyword = editSearch.getText() == null ? "" : editSearch.getText().toString();
        int position = Math.max(tabStatus.getSelectedTabPosition(), 0);
        String status = position < STATUS_BY_TAB.length ? STATUS_BY_TAB[position] : null;
        int count = adapter.setFilter(keyword, status);
        textCount.setText(getString(R.string.orders_count, count));
        textEmpty.setText(R.string.orders_empty);
        textEmpty.setVisibility(count == 0 ? View.VISIBLE : View.GONE);
    }
}