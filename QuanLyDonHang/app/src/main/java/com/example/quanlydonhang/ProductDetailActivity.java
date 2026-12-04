package com.example.quanlydonhang;

import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.quanlydonhang.api.ApiCallback;
import com.example.quanlydonhang.api.ApiClient;
import com.example.quanlydonhang.api.CategoryResponse;
import com.example.quanlydonhang.api.DeleteResponse;
import com.example.quanlydonhang.api.ProductRequest;
import com.example.quanlydonhang.api.ProductResponse;
import com.example.quanlydonhang.api.StatusRequest;
import com.example.quanlydonhang.api.VariantResponse;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import retrofit2.Call;

public class ProductDetailActivity extends AppCompatActivity {

    public static final String EXTRA_PRODUCT_ID = "product_id";
    public static final String EXTRA_ROLE = "role";

    private static final int MAX_NAME = 150;
    private static final int MAX_DESCRIPTION = 2000;
    private static final NumberFormat MONEY =
            NumberFormat.getIntegerInstance(Locale.forLanguageTag("vi-VN"));

    private TextInputLayout layoutName;
    private TextInputLayout layoutCategory;
    private TextInputLayout layoutDescription;
    private TextInputEditText editName;
    private TextInputEditText editDescription;
    private MaterialAutoCompleteTextView editCategory;
    private MaterialSwitch switchActive;
    private LinearLayout variantsContainer;
    private TextView textVariantsTitle;
    private TextView textVariantsEmpty;
    private MaterialButton buttonAddVariant;
    private MaterialButton buttonSave;
    private MaterialButton buttonDelete;
    private MaterialToolbar toolbar;

    private ArrayAdapter<String> categoryAdapter;
    private final List<CategoryResponse> categories = new ArrayList<>();
    private final List<VariantItem> currentVariants = new ArrayList<>();

    private long productId;
    private boolean creating;
    private boolean isOwner;
    private boolean categoriesLoaded = false;
    private boolean productLoaded = false;
    private boolean variantsLoaded = false;
    private boolean loadedActive = true;
    private String loadedName = "";
    private boolean saving = false;
    private boolean deleting = false;

    private Call<ProductResponse> productCall;
    private Call<List<VariantResponse>> variantsCall;
    private Call<List<CategoryResponse>> categoriesCall;
    private Call<ProductResponse> saveCall;
    private Call<ProductResponse> statusCall;
    private Call<DeleteResponse> deleteCall;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_product_detail);

        // Thanh tieu de nam duoi thanh trang thai.
        toolbar = findViewById(R.id.toolbar);
        final int toolbarTop = toolbar.getPaddingTop();
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.detail_root), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, 0, bars.right, bars.bottom);
            toolbar.setPadding(toolbar.getPaddingLeft(), toolbarTop + bars.top,
                    toolbar.getPaddingRight(), toolbar.getPaddingBottom());
            return insets;
        });
        toolbar.setNavigationOnClickListener(v -> finish());

        // Doc du lieu do man hinh truoc gui sang. id = 0 nghia la dang them san pham moi.
        productId = getIntent().getLongExtra(EXTRA_PRODUCT_ID, 0L);
        isOwner = "OWNER".equals(getIntent().getStringExtra(EXTRA_ROLE));
        creating = productId == 0L;

        // Chi OWNER duoc them san pham (giong quy tac cua API).
        if (creating && !isOwner) {
            finish();
            return;
        }

        layoutName = findViewById(R.id.layout_name);
        layoutCategory = findViewById(R.id.layout_category);
        layoutDescription = findViewById(R.id.layout_description);
        editName = findViewById(R.id.edit_name);
        editDescription = findViewById(R.id.edit_description);
        editCategory = findViewById(R.id.edit_category);
        switchActive = findViewById(R.id.switch_active);
        variantsContainer = findViewById(R.id.variants_container);
        textVariantsTitle = findViewById(R.id.text_variants_title);
        textVariantsEmpty = findViewById(R.id.text_variants_empty);
        buttonAddVariant = findViewById(R.id.button_add_variant);
        buttonSave = findViewById(R.id.button_save);
        buttonDelete = findViewById(R.id.button_delete_product);

        toolbar.setTitle(creating ? R.string.product_add_title : R.string.product_detail_title);

        // Danh sach tha xuong chon loai san pham (do danh muc tai tu may chu).
        categoryAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_dropdown_item_1line, new ArrayList<String>());
        editCategory.setAdapter(categoryAdapter);

        // Cong tac doi chu theo trang thai.
        switchActive.setOnCheckedChangeListener((button, checked) ->
                switchActive.setText(checked ? R.string.status_on : R.string.status_off));

        if (creating) {
            switchActive.setChecked(true);
        } else {
            loadFromServer();
        }
        if (isOwner) {
            loadCategories();
        }

        // Nut them bien the: chi OWNER, va chi khi san pham da ton tai.
        buttonAddVariant.setVisibility(isOwner && !creating ? View.VISIBLE : View.GONE);
        buttonAddVariant.setOnClickListener(v -> showVariantDialog(null));

        // Nut xoa san pham: chi OWNER, va chi khi san pham da ton tai.
        buttonDelete.setVisibility(isOwner && !creating ? View.VISIBLE : View.GONE);
        buttonDelete.setOnClickListener(v -> askDelete());

        refreshVariants();

        // Nhan vien chi duoc xem.
        if (!isOwner) {
            findViewById(R.id.text_read_only).setVisibility(View.VISIBLE);
            layoutName.setEnabled(false);
            layoutCategory.setEnabled(false);
            layoutDescription.setEnabled(false);
            switchActive.setEnabled(false);
            buttonSave.setVisibility(View.GONE);
        }

        buttonSave.setOnClickListener(v -> saveProduct());
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        cancel(productCall);
        cancel(variantsCall);
        cancel(categoriesCall);
        cancel(saveCall);
        cancel(statusCall);
        // Khong huy deleteCall: lenh xoa da gui thi de may chu hoan tat.
    }

    private void cancel(Call<?> call) {
        if (call != null) {
            call.cancel();
        }
    }

    /** Tai san pham va cac bien the cua no tu may chu. */
    private void loadFromServer() {
        productCall = ApiClient.getService().product(productId);
        productCall.enqueue(new ApiCallback<ProductResponse>() {
            @Override
            public void onSuccess(ProductResponse body) {
                if (body == null) {
                    finish();
                    return;
                }
                editName.setText(body.getName());
                editCategory.setText(body.getCategoryName(), false); // false: khong loc danh sach
                editDescription.setText(body.getDescription());
                switchActive.setChecked(body.isActive());
                switchActive.setText(body.isActive() ? R.string.status_on : R.string.status_off);
                loadedActive = body.isActive();
                loadedName = body.getName() == null ? "" : body.getName();
                productLoaded = true;
            }

            @Override
            public void onError(int httpCode, String message) {
                Toast.makeText(ProductDetailActivity.this, message, Toast.LENGTH_LONG).show();
                if (httpCode == 404) {
                    finish();
                }
            }
        });

        loadVariants();
    }

    /** Tai (hoac tai lai) cac bien the cua san pham tu may chu. */
    private void loadVariants() {
        cancel(variantsCall);
        variantsCall = ApiClient.getService().variants(null, productId, null, null);
        variantsCall.enqueue(new ApiCallback<List<VariantResponse>>() {
            @Override
            public void onSuccess(List<VariantResponse> body) {
                currentVariants.clear();
                if (body != null) {
                    for (VariantResponse v : body) {
                        currentVariants.add(v.toItem());
                    }
                }
                variantsLoaded = true;
                refreshVariants();
            }

            @Override
            public void onError(int httpCode, String message) {
                Toast.makeText(ProductDetailActivity.this, message, Toast.LENGTH_LONG).show();
            }
        });
    }

    /** Tai danh muc tu may chu; danh sach chon chi gom danh muc dang hoat dong. */
    private void loadCategories() {
        categoriesCall = ApiClient.getService().categories(null, null);
        categoriesCall.enqueue(new ApiCallback<List<CategoryResponse>>() {
            @Override
            public void onSuccess(List<CategoryResponse> body) {
                categories.clear();
                categoryAdapter.clear();
                if (body != null) {
                    for (CategoryResponse c : body) {
                        categories.add(c);
                        if (c.isActive()) {
                            categoryAdapter.add(c.getName());
                        }
                    }
                }
                categoryAdapter.notifyDataSetChanged();
                categoriesLoaded = true;
            }

            @Override
            public void onError(int httpCode, String message) {
                Toast.makeText(ProductDetailActivity.this, message, Toast.LENGTH_LONG).show();
            }
        });
    }

    private CategoryResponse findCategory(String name) {
        for (CategoryResponse c : categories) {
            if (c.getName().equalsIgnoreCase(name)) {
                return c;
            }
        }
        return null;
    }

    /** Ve lai toan bo danh sach the bien the. */
    private void refreshVariants() {
        variantsContainer.removeAllViews();

        if (creating) {
            textVariantsTitle.setText(R.string.variants_title_plain);
            textVariantsEmpty.setText(R.string.variants_create_note);
            textVariantsEmpty.setVisibility(View.VISIBLE);
            return;
        }

        List<VariantItem> variants = currentVariants;
        textVariantsTitle.setText(getString(R.string.variants_title, variants.size()));
        textVariantsEmpty.setText(R.string.variants_empty);
        textVariantsEmpty.setVisibility(variants.isEmpty() ? View.VISIBLE : View.GONE);

        for (VariantItem variant : variants) {
            variantsContainer.addView(createVariantView(variant));
        }
    }

    /** Tao mot the bien the tu item_variant.xml. */
    private View createVariantView(VariantItem variant) {
        View view = getLayoutInflater().inflate(R.layout.item_variant, variantsContainer, false);

        TextView textSku = view.findViewById(R.id.text_sku);
        TextView textStatus = view.findViewById(R.id.text_variant_status);
        TextView textColorSize = view.findViewById(R.id.text_color_size);
        TextView textPrice = view.findViewById(R.id.text_variant_price);
        TextView textCost = view.findViewById(R.id.text_variant_cost);
        TextView textStock = view.findViewById(R.id.text_variant_stock);

        textSku.setText(variant.getSku());
        textColorSize.setText(getString(R.string.variant_color_size,
                variant.getColor(), variant.getSize()));
        textPrice.setText(getString(R.string.variant_price, MONEY.format(variant.getPrice())));

        // Gia von chi OWNER duoc thay (giong API).
        if (isOwner) {
            textCost.setVisibility(View.VISIBLE);
            if (variant.getCostPrice() == null) {
                textCost.setText(R.string.variant_cost_missing);
            } else {
                textCost.setText(getString(R.string.variant_cost,
                        MONEY.format(variant.getCostPrice())));
            }
        } else {
            textCost.setVisibility(View.GONE);
        }

        // Ton bang 0 la "Het hang"; con hang nhung duoi nguong la "Sap het hang".
        String stockText = getString(R.string.variant_stock,
                variant.getStockQuantity(), variant.getLowStockThreshold());
        if (variant.getStockQuantity() == 0) {
            stockText = stockText + " · " + getString(R.string.product_out_of_stock);
        } else if (variant.isLowStock()) {
            stockText = stockText + " · " + getString(R.string.variant_low);
        }
        textStock.setText(stockText);
        textStock.setTextColor(ContextCompat.getColor(this,
                variant.isLowStock() ? R.color.danger : R.color.text_secondary));

        if (variant.isActive()) {
            textStatus.setText(R.string.status_on);
            textStatus.setBackgroundResource(R.drawable.bg_status_on);
            textStatus.setTextColor(ContextCompat.getColor(this, R.color.status_on_text));
        } else {
            textStatus.setText(R.string.status_off);
            textStatus.setBackgroundResource(R.drawable.bg_status_off);
            textStatus.setTextColor(ContextCompat.getColor(this, R.color.status_off_text));
        }

        // Bam vao the: OWNER mo hop thoai sua, nhan vien nhan thong bao.
        view.setOnClickListener(v -> {
            if (isOwner) {
                showVariantDialog(variant);
            } else {
                Toast.makeText(this, R.string.toast_variant_owner_only,
                        Toast.LENGTH_SHORT).show();
            }
        });
        return view;
    }

    /** existing = null la them bien the moi, khac null la sua bien the do. */
    private void showVariantDialog(VariantItem existing) {
        VariantFormDialog.show(this, productId, existing, this::loadVariants);
    }

    /** Khoa hoac mo cac nut theo trang thai dang luu / dang xoa. */
    private void updateButtons() {
        boolean busy = saving || deleting;
        buttonSave.setEnabled(!busy);
        buttonSave.setText(saving ? R.string.products_saving : R.string.button_save_product);
        buttonDelete.setEnabled(!busy);
        buttonDelete.setText(deleting ? R.string.prodel_deleting : R.string.prodel_button);
        buttonAddVariant.setEnabled(!busy);
    }

    private void setSaving(boolean value) {
        saving = value;
        updateButtons();
    }

    private void setDeleting(boolean value) {
        deleting = value;
        updateButtons();
    }

    // ---------------------------------------------------------------- XOA SAN PHAM

    /** Hoi xac nhan truoc khi xoa. */
    private void askDelete() {
        if (saving || deleting) {
            return;
        }
        String name = editName.getText() == null || editName.getText().toString().trim().isEmpty()
                ? loadedName : editName.getText().toString().trim();
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.prodel_title)
                .setMessage(getString(R.string.prodel_message, name))
                .setNegativeButton(R.string.prodel_cancel, null)
                .setPositiveButton(R.string.prodel_confirm, (dialog, which) -> runDelete())
                .show();
    }

    /** Goi DELETE /api/products/{id}; thanh cong thi dong man hinh, loi thi hien cau cua may chu. */
    private void runDelete() {
        if (deleting || saving) {
            return;
        }
        setDeleting(true);
        deleteCall = ApiClient.getService().deleteProduct(productId);
        deleteCall.enqueue(new ApiCallback<DeleteResponse>() {
            @Override
            public void onSuccess(DeleteResponse body) {
                String message = body == null || body.getMessage() == null
                        ? getString(R.string.prodel_confirm) : body.getMessage();
                Toast.makeText(getApplicationContext(), message, Toast.LENGTH_LONG).show();
                if (!isDestroyed()) {
                    finish();
                }
            }

            @Override
            public void onError(int httpCode, String message) {
                if (isDestroyed()) {
                    return;
                }
                setDeleting(false);
                if (httpCode == 404) {
                    // San pham da bi xoa o noi khac: bao roi dong man hinh.
                    Toast.makeText(ProductDetailActivity.this, message, Toast.LENGTH_LONG).show();
                    finish();
                    return;
                }
                new MaterialAlertDialogBuilder(ProductDetailActivity.this)
                        .setTitle(R.string.prodel_error_title)
                        .setMessage(message)
                        .setPositiveButton(R.string.prodel_ok, null)
                        .show();
            }
        });
    }

    // ---------------------------------------------------------------- LUU SAN PHAM

    /** Kiem tra du lieu theo quy tac cua API roi them hoac sua san pham. */
    private void saveProduct() {
        if (saving || deleting) {
            return;
        }
        layoutName.setError(null);
        layoutCategory.setError(null);
        layoutDescription.setError(null);

        final String name = editName.getText() == null
                ? "" : editName.getText().toString().trim();
        String categoryName = editCategory.getText() == null
                ? "" : editCategory.getText().toString().trim();
        final String description = editDescription.getText() == null
                ? "" : editDescription.getText().toString().trim();

        boolean valid = true;
        if (name.isEmpty()) {
            layoutName.setError(getString(R.string.error_name_empty));
            valid = false;
        } else if (name.length() > MAX_NAME) {
            layoutName.setError(getString(R.string.error_name_long));
            valid = false;
        }
        if (categoryName.isEmpty()) {
            layoutCategory.setError(getString(R.string.error_category_empty));
            valid = false;
        }
        if (description.length() > MAX_DESCRIPTION) {
            layoutDescription.setError(getString(R.string.error_description_long));
            valid = false;
        }
        if (!valid) {
            return;
        }

        if (!categoriesLoaded || (!creating && !productLoaded)) {
            Toast.makeText(this, R.string.products_not_ready, Toast.LENGTH_SHORT).show();
            return;
        }
        final CategoryResponse category = findCategory(categoryName);
        if (category == null) {
            layoutCategory.setError(getString(R.string.error_category_empty));
            return;
        }

        // Dang chuyen tu Dang ban sang Ngung ban: canh bao neu cac bien the con ton.
        boolean stopping = !creating && loadedActive && !switchActive.isChecked();
        if (stopping) {
            if (!variantsLoaded) {
                Toast.makeText(this, R.string.products_not_ready, Toast.LENGTH_SHORT).show();
                return;
            }
            long totalStock = 0;
            for (VariantItem variant : currentVariants) {
                totalStock += variant.getStockQuantity();
            }
            if (totalStock > 0) {
                new MaterialAlertDialogBuilder(this)
                        .setTitle(R.string.prodel_stop_title)
                        .setMessage(getString(R.string.prodel_stop_message, name, totalStock))
                        .setNegativeButton(R.string.prodel_cancel, null)
                        .setPositiveButton(R.string.prodel_stop_confirm,
                                (dialog, which) -> sendSave(category, name, description))
                        .show();
                return;
            }
        }
        sendSave(category, name, description);
    }

    /** Gui yeu cau them hoac sua san pham (sau khi da kiem tra xong). */
    private void sendSave(CategoryResponse category, String name, String description) {
        if (saving || deleting) {
            return;
        }
        setSaving(true);
        ProductRequest request = new ProductRequest(category.getId(), name, description);
        saveCall = creating
                ? ApiClient.getService().createProduct(request)
                : ApiClient.getService().updateProduct(productId, request);

        saveCall.enqueue(new ApiCallback<ProductResponse>() {
            @Override
            public void onSuccess(ProductResponse body) {
                if (body != null) {
                    // Tu day san pham da ton tai tren may chu: neu doi trang thai loi thi
                    // bam Luu lai se la SUA chu khong con la THEM.
                    productId = body.getId();
                    creating = false;
                    productLoaded = true;
                    loadedActive = body.isActive();
                    loadedName = body.getName() == null ? "" : body.getName();
                }
                boolean wanted = switchActive.isChecked();
                if (body != null && body.isActive() != wanted) {
                    changeStatus(wanted);
                } else {
                    finishSaved();
                }
            }

            @Override
            public void onError(int httpCode, String message) {
                setSaving(false);
                if (httpCode == 409 && message.contains("Tên sản phẩm")) {
                    layoutName.setError(message);
                } else {
                    Toast.makeText(ProductDetailActivity.this, message, Toast.LENGTH_LONG).show();
                }
            }
        });
    }

    /** Doi trang thai Dang ban / Ngung ban bang PATCH (may chu tach rieng voi PUT). */
    private void changeStatus(final boolean wanted) {
        statusCall = ApiClient.getService().setProductStatus(productId, new StatusRequest(wanted));
        statusCall.enqueue(new ApiCallback<ProductResponse>() {
            @Override
            public void onSuccess(ProductResponse body) {
                loadedActive = wanted;
                finishSaved();
            }

            @Override
            public void onError(int httpCode, String message) {
                setSaving(false);
                Toast.makeText(ProductDetailActivity.this,
                        getString(R.string.products_status_failed, message),
                        Toast.LENGTH_LONG).show();
            }
        });
    }

    private void finishSaved() {
        Toast.makeText(this, R.string.toast_product_saved, Toast.LENGTH_SHORT).show();
        finish();
    }
}