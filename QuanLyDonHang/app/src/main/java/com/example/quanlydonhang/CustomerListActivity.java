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
import com.example.quanlydonhang.api.CustomerResponse;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.textfield.TextInputEditText;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;

public class CustomerListActivity extends AppCompatActivity {

    private CustomerAdapter adapter;
    private RecyclerView recycler;
    private TextInputEditText editSearch;
    private TextView textCount;
    private TextView textEmpty;
    private Call<List<CustomerResponse>> loadCall;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_customer_list);

        // Thanh tieu de nam duoi thanh trang thai.
        final MaterialToolbar toolbar = findViewById(R.id.toolbar);
        final int toolbarTop = toolbar.getPaddingTop();
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.customer_root), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, 0, bars.right, bars.bottom);
            toolbar.setPadding(toolbar.getPaddingLeft(), toolbarTop + bars.top,
                    toolbar.getPaddingRight(), toolbar.getPaddingBottom());
            return insets;
        });

        // Nut mui ten quay lai tren thanh tieu de.
        toolbar.setNavigationOnClickListener(v -> finish());

        editSearch = findViewById(R.id.edit_search);
        textCount = findViewById(R.id.text_count);
        textEmpty = findViewById(R.id.text_empty);
        recycler = findViewById(R.id.recycler_customers);
        recycler.setLayoutManager(new LinearLayoutManager(this));

        // Nut Them khach hang: mo hop thoai them, luu xong thi tai lai danh sach tu may chu.
        findViewById(R.id.fab_add_customer).setOnClickListener(v ->
                CustomerFormDialog.show(this, null, saved -> {
                    // Xoa o tim kiem de thay khach vua them
                    if (editSearch.getText() != null && editSearch.getText().length() > 0) {
                        editSearch.setText("");
                    }
                    loadCustomers();
                }));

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
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Tai lai tu may chu moi khi quay ve man hinh nay.
        loadCustomers();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (loadCall != null) {
            loadCall.cancel();
        }
    }

    private void loadCustomers() {
        if (loadCall != null) {
            loadCall.cancel();
        }
        textCount.setText(R.string.customers_loading);
        textEmpty.setVisibility(View.GONE);

        loadCall = ApiClient.getService().customers(null);
        loadCall.enqueue(new ApiCallback<List<CustomerResponse>>() {
            @Override
            public void onSuccess(List<CustomerResponse> body) {
                List<CustomerItem> items = new ArrayList<>();
                if (body != null) {
                    for (CustomerResponse r : body) {
                        items.add(r.toItem());
                    }
                }
                adapter = new CustomerAdapter(items, item -> {
                    Intent intent = new Intent(CustomerListActivity.this,
                            CustomerDetailActivity.class);
                    intent.putExtra("customerId", item.getId());
                    startActivity(intent);
                });
                recycler.setAdapter(adapter);
                applyFilter();
            }

            @Override
            public void onError(int httpCode, String message) {
                textCount.setText(R.string.customers_load_failed);
                Toast.makeText(CustomerListActivity.this, message, Toast.LENGTH_LONG).show();
                if (adapter == null) {
                    textEmpty.setText(message);
                    textEmpty.setVisibility(View.VISIBLE);
                }
            }
        });
    }

    private void applyFilter() {
        if (adapter == null) {
            return; // Chua tai xong danh sach
        }
        String keyword = editSearch.getText() == null ? "" : editSearch.getText().toString();
        int count = adapter.setFilter(keyword);
        textCount.setText(getString(R.string.customers_count, count));
        textEmpty.setText(R.string.customers_empty);
        textEmpty.setVisibility(count == 0 ? View.VISIBLE : View.GONE);
    }
}