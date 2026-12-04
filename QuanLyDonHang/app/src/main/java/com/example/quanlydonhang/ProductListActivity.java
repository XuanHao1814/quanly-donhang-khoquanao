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
import com.example.quanlydonhang.api.ProductResponse;
import com.example.quanlydonhang.api.VariantResponse;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.textfield.TextInputEditText;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;

public class ProductListActivity extends AppCompatActivity {

    private ProductAdapter adapter;
    private RecyclerView recycler;
    private TextInputEditText editSearch;
    private TabLayout tabStatus;
    private TextView textEmpty;
    private String roleText = "STAFF";

    private Call<List<ProductResponse>> productsCall;
    private Call<List<VariantResponse>> variantsCall;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_product_list);

        // Thanh tieu de nam duoi thanh trang thai.
        final MaterialToolbar toolbar = findViewById(R.id.toolbar);
        final int toolbarTop = toolbar.getPaddingTop();
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.product_root), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, 0, bars.right, bars.bottom);
            toolbar.setPadding(toolbar.getPaddingLeft(), toolbarTop + bars.top,
                    toolbar.getPaddingRight(), toolbar.getPaddingBottom());
            return insets;
        });

        // Nut mui ten quay lai tren thanh tieu de.
        toolbar.setNavigationOnClickListener(v -> finish());

        // Chi OWNER thay nut Them san pham (giong quy tac cua API).
        final boolean isOwner = "OWNER".equals(getIntent().getStringExtra("role"));
        roleText = isOwner ? "OWNER" : "STAFF";

        View fabAdd = findViewById(R.id.fab_add);
        fabAdd.setVisibility(isOwner ? View.VISIBLE : View.GONE);
        fabAdd.setOnClickListener(v -> openDetail(0L)); // id = 0 nghia la them san pham moi

        // Nut quan ly danh muc: chi OWNER thay.
        View buttonCategories = findViewById(R.id.button_categories);
        buttonCategories.setVisibility(isOwner ? View.VISIBLE : View.GONE);
        buttonCategories.setOnClickListener(v ->
                startActivity(new Intent(ProductListActivity.this, CategoryListActivity.class)));
        editSearch = findViewById(R.id.edit_search);
        tabStatus = findViewById(R.id.tab_status);
        textEmpty = findViewById(R.id.text_empty);

        recycler = findViewById(R.id.recycler_products);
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

    /** Chay moi khi man hinh hien ra: tai lai tu may chu. */
    @Override
    protected void onResume() {
        super.onResume();
        loadProducts();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        cancelCalls();
    }

    private void cancelCalls() {
        if (productsCall != null) {
            productsCall.cancel();
        }
        if (variantsCall != null) {
            variantsCall.cancel();
        }
    }

    /** Buoc 1: tai san pham. Buoc 2 (sau khi xong buoc 1): tai bien the de tinh thong ke. */
    private void loadProducts() {
        cancelCalls();
        if (adapter == null) {
            textEmpty.setText(R.string.products_loading);
            textEmpty.setVisibility(View.VISIBLE);
        }

        productsCall = ApiClient.getService().products(null, null, null);
        productsCall.enqueue(new ApiCallback<List<ProductResponse>>() {
            @Override
            public void onSuccess(List<ProductResponse> products) {
                loadVariants(products == null ? new ArrayList<ProductResponse>() : products);
            }

            @Override
            public void onError(int httpCode, String message) {
                showLoadError(message);
            }
        });
    }

    private void loadVariants(final List<ProductResponse> products) {
        variantsCall = ApiClient.getService().variants(null, null, null, null);
        variantsCall.enqueue(new ApiCallback<List<VariantResponse>>() {
            @Override
            public void onSuccess(List<VariantResponse> variants) {
                List<VariantResponse> all = variants == null
                        ? new ArrayList<VariantResponse>() : variants;
                adapter = new ProductAdapter(buildItems(products, all),
                        item -> openDetail(item.getId()));
                recycler.setAdapter(adapter);
                applyFilter();
            }

            @Override
            public void onError(int httpCode, String message) {
                showLoadError(message);
            }
        });
    }

    /** Tinh so bien the, tong ton kho, gia thap nhat va cao nhat cho tung san pham. */
    private List<ProductItem> buildItems(List<ProductResponse> products,
                                         List<VariantResponse> variants) {
        List<ProductItem> items = new ArrayList<>();
        for (ProductResponse p : products) {
            int count = 0;
            int stock = 0;
            long min = Long.MAX_VALUE;
            long max = 0;
            for (VariantResponse v : variants) {
                if (v.getProductId() == p.getId()) {
                    count++;
                    stock += v.getStockQuantity();
                    min = Math.min(min, v.getPriceValue());
                    max = Math.max(max, v.getPriceValue());
                }
            }
            if (count == 0) {
                min = 0;
            }
            items.add(p.toItem(count, stock, min, max));
        }
        return items;
    }

    private void showLoadError(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
        if (adapter == null) {
            textEmpty.setText(message);
            textEmpty.setVisibility(View.VISIBLE);
        }
    }

    private void openDetail(long productId) {
        Intent intent = new Intent(ProductListActivity.this, ProductDetailActivity.class);
        intent.putExtra(ProductDetailActivity.EXTRA_PRODUCT_ID, productId);
        intent.putExtra(ProductDetailActivity.EXTRA_ROLE, roleText);
        startActivity(intent);
    }

    private void applyFilter() {
        if (adapter == null) {
            return; // Chua tai xong
        }
        String keyword = editSearch.getText() == null
                ? ""
                : editSearch.getText().toString();
        int position = tabStatus.getSelectedTabPosition();
        // 0 = Tat ca, 1 = Dang ban, 2 = Ngung ban
        int count = adapter.setFilter(keyword, Math.max(position, 0));
        textEmpty.setText(R.string.products_empty);
        textEmpty.setVisibility(count == 0 ? View.VISIBLE : View.GONE);
    }
}