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
import com.example.quanlydonhang.api.CategoryResponse;
import com.example.quanlydonhang.api.SessionManager;
import com.google.android.material.appbar.MaterialToolbar;

import java.util.List;

import retrofit2.Call;

/** Man hinh quan ly danh muc: chi OWNER duoc vao (giong quy tac cua API). */
public class CategoryListActivity extends AppCompatActivity {

    private CategoryAdapter adapter;
    private TextView textEmpty;
    private Call<List<CategoryResponse>> listCall;
    private boolean hasData = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Nhan vien khong duoc vao man hinh nay.
        if (!SessionManager.isLoggedIn() || !"OWNER".equals(SessionManager.getUser().getRole())) {
            finish();
            return;
        }

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_category_list);

        // Thanh tieu de nam duoi thanh trang thai.
        final MaterialToolbar toolbar = findViewById(R.id.toolbar);
        final int toolbarTop = toolbar.getPaddingTop();
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.category_root), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, 0, bars.right, bars.bottom);
            toolbar.setPadding(toolbar.getPaddingLeft(), toolbarTop + bars.top,
                    toolbar.getPaddingRight(), toolbar.getPaddingBottom());
            return insets;
        });
        toolbar.setNavigationOnClickListener(v -> finish());

        textEmpty = findViewById(R.id.text_cat_empty);

        RecyclerView recycler = findViewById(R.id.recycler_categories);
        recycler.setLayoutManager(new LinearLayoutManager(this));
        adapter = new CategoryAdapter(item ->
                CategoryFormDialog.show(this, item, this::loadCategories));
        recycler.setAdapter(adapter);

        findViewById(R.id.fab_add_category).setOnClickListener(v ->
                CategoryFormDialog.show(this, null, this::loadCategories));

        loadCategories();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (listCall != null) {
            listCall.cancel();
        }
    }

    /** Tai (hoac tai lai) toan bo danh muc tu may chu. */
    private void loadCategories() {
        if (listCall != null) {
            listCall.cancel();
        }
        if (!hasData) {
            textEmpty.setText(R.string.cat_loading);
            textEmpty.setVisibility(View.VISIBLE);
        }
        listCall = ApiClient.getService().categories(null, null);
        listCall.enqueue(new ApiCallback<List<CategoryResponse>>() {
            @Override
            public void onSuccess(List<CategoryResponse> body) {
                hasData = true;
                adapter.setItems(body);
                boolean empty = body == null || body.isEmpty();
                textEmpty.setText(R.string.cat_empty);
                textEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
            }

            @Override
            public void onError(int httpCode, String message) {
                Toast.makeText(CategoryListActivity.this, message, Toast.LENGTH_LONG).show();
                if (!hasData) {
                    textEmpty.setText(message);
                    textEmpty.setVisibility(View.VISIBLE);
                }
            }
        });
    }
}