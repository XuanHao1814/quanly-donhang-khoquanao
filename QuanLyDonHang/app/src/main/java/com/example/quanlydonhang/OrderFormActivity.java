package com.example.quanlydonhang;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.quanlydonhang.api.ApiCallback;
import com.example.quanlydonhang.api.ApiClient;
import com.example.quanlydonhang.api.CustomerResponse;
import com.example.quanlydonhang.api.OrderCreateRequest;
import com.example.quanlydonhang.api.OrderResponse;
import com.example.quanlydonhang.api.VariantResponse;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.text.Normalizer;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

import retrofit2.Call;

/**
 * Man hinh tao don hang (buoc A2): chon khach, nguoi nhan, nhieu dong san pham (bien the),
 * so luong, phi ship, giam gia va tong tien xem truoc.
 * Chua luu len may chu (se lam o buoc A3). So tien o day chi de xem truoc: may chu tu kiem tra
 * gia, ton kho va tinh lai tong tien khi luu.
 */
public class OrderFormActivity extends AppCompatActivity {

    // Gioi han theo OrderCreateRequest cua may chu
    private static final int MAX_NAME = 100;
    private static final int MAX_ADDRESS = 255;
    private static final int MAX_NOTE = 255;
    private static final int MAX_LINES = 50;
    private static final int MAX_QTY = 1000;
    private static final long MAX_SHIPPING = 100_000_000L;
    private static final long MAX_DISCOUNT = 1_000_000_000L;
    private static final Pattern RECEIVER_PHONE = Pattern.compile("[0-9+\\-. ()]{8,20}");

    private static final NumberFormat MONEY =
            NumberFormat.getIntegerInstance(Locale.forLanguageTag("vi-VN"));

    private static final String KEY_CUSTOMER_ID = "customer_id";
    private static final String KEY_CUSTOMER_NAME = "customer_name";
    private static final String KEY_CUSTOMER_PHONE = "customer_phone";
    private static final String KEY_CUSTOMER_ADDRESS = "customer_address";
    private static final String KEY_LINE_IDS = "line_ids";
    private static final String KEY_LINE_NAMES = "line_names";
    private static final String KEY_LINE_SKUS = "line_skus";
    private static final String KEY_LINE_COLORS = "line_colors";
    private static final String KEY_LINE_SIZES = "line_sizes";
    private static final String KEY_LINE_PRICES = "line_prices";
    private static final String KEY_LINE_STOCKS = "line_stocks";
    private static final String KEY_LINE_QTYS = "line_qtys";

    /** Mot dong san pham trong don (du lieu tai thoi diem chon, chi de hien thi va xem truoc). */
    private static final class Line {
        final long variantId;
        final String productName;
        final String sku;
        final String color;
        final String size;
        final long price;
        final int stock;
        int quantity;

        Line(long variantId, String productName, String sku, String color, String size,
             long price, int stock, int quantity) {
            this.variantId = variantId;
            this.productName = productName;
            this.sku = sku;
            this.color = color;
            this.size = size;
            this.price = price;
            this.stock = stock;
            this.quantity = quantity;
        }

        int maxQuantity() {
            return Math.min(stock, MAX_QTY);
        }
    }

    /** Bo qua cac ham khong can, chi can viet afterChanged. */
    private abstract static class SimpleWatcher implements TextWatcher {
        @Override
        public void beforeTextChanged(CharSequence s, int start, int count, int after) {
        }

        @Override
        public void onTextChanged(CharSequence s, int start, int before, int count) {
        }

        @Override
        public void afterTextChanged(Editable s) {
            afterChanged();
        }

        abstract void afterChanged();
    }

    private CustomerItem customer; // null cho den khi chon khach
    private final List<Line> lines = new ArrayList<>();

    private TextView textCustomerName;
    private TextView textCustomerPhone;
    private TextView textCustomerError;
    private MaterialButton buttonPick;

    private TextInputLayout layoutName;
    private TextInputLayout layoutPhone;
    private TextInputLayout layoutAddress;
    private TextInputLayout layoutShipping;
    private TextInputLayout layoutDiscount;
    private TextInputLayout layoutNote;
    private TextInputEditText editName;
    private TextInputEditText editPhone;
    private TextInputEditText editAddress;
    private TextInputEditText editShipping;
    private TextInputEditText editDiscount;
    private TextInputEditText editNote;

    private LinearLayout linesContainer;
    private TextView textLinesTitle;
    private TextView textLinesEmpty;
    private TextView textLinesError;
    private TextView textSubtotal;
    private TextView textDiscountLine;
    private TextView textShippingLine;
    private TextView textTotal;

    private Call<List<CustomerResponse>> pickCall;
    private Call<List<VariantResponse>> variantCall;
    private MaterialButton buttonSave;
    private boolean saving = false;
    /** Co gia tri nay trong Intent nghia la dang sua don nhap co ma do. */
    public static final String EXTRA_ORDER_ID = "order_id";
    private static final String KEY_EDIT_LOADED = "edit_loaded";

    private long editOrderId = 0L;        // lon hon 0: dang sua don nhap
    private boolean editLoaded = false;   // da dien san du lieu don de sua
    private Call<OrderResponse> orderCall;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_order_form);

        // Thanh tieu de nam duoi thanh trang thai.
        final MaterialToolbar toolbar = findViewById(R.id.toolbar);
        final int toolbarTop = toolbar.getPaddingTop();
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.order_form_root),
                (v, insets) -> {
                    Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
                    v.setPadding(bars.left, 0, bars.right, bars.bottom);
                    toolbar.setPadding(toolbar.getPaddingLeft(), toolbarTop + bars.top,
                            toolbar.getPaddingRight(), toolbar.getPaddingBottom());
                    return insets;
                });
        toolbar.setNavigationOnClickListener(v -> finish());

        textCustomerName = findViewById(R.id.text_oform_customer_name);
        textCustomerPhone = findViewById(R.id.text_oform_customer_phone);
        textCustomerError = findViewById(R.id.text_oform_customer_error);
        buttonPick = findViewById(R.id.button_oform_pick);

        layoutName = findViewById(R.id.layout_oform_name);
        layoutPhone = findViewById(R.id.layout_oform_phone);
        layoutAddress = findViewById(R.id.layout_oform_address);
        layoutShipping = findViewById(R.id.layout_oform_shipping);
        layoutDiscount = findViewById(R.id.layout_oform_discount);
        layoutNote = findViewById(R.id.layout_oform_note);
        editName = findViewById(R.id.edit_oform_name);
        editPhone = findViewById(R.id.edit_oform_phone);
        editAddress = findViewById(R.id.edit_oform_address);
        editShipping = findViewById(R.id.edit_oform_shipping);
        editDiscount = findViewById(R.id.edit_oform_discount);
        editNote = findViewById(R.id.edit_oform_note);

        linesContainer = findViewById(R.id.oform_lines_container);
        textLinesTitle = findViewById(R.id.text_oform_lines_title);
        textLinesEmpty = findViewById(R.id.text_oform_lines_empty);
        textLinesError = findViewById(R.id.text_oform_lines_error);
        textSubtotal = findViewById(R.id.text_oform_subtotal);
        textDiscountLine = findViewById(R.id.text_oform_discount_line);
        textShippingLine = findViewById(R.id.text_oform_shipping_line);
        textTotal = findViewById(R.id.text_oform_total);

        // Khoi phuc khach va cac dong san pham khi xoay man hinh (cac o nhap tu khoi phuc theo id).
        if (savedInstanceState != null) {
            restoreState(savedInstanceState);
        }
        showCustomer();

        buttonPick.setOnClickListener(v -> showCustomerPicker());
        findViewById(R.id.button_oform_add_line).setOnClickListener(v -> showVariantPicker());
        buttonSave = findViewById(R.id.button_oform_save);
        buttonSave.setOnClickListener(v -> onSaveClicked());

        // Che do sua don nhap: tai don tu may chu roi dien san man hinh.
        editOrderId = getIntent().getLongExtra(EXTRA_ORDER_ID, 0L);
        if (editOrderId > 0) {
            toolbar.setTitle(R.string.oform_title_edit);
            buttonSave.setText(saveLabel());
            if (!editLoaded) {
                loadOrderForEdit();
            }
        }

        // Go phi ship hoac giam gia thi tinh lai tong ngay.
        SimpleWatcher moneyWatcher = new SimpleWatcher() {
            @Override
            void afterChanged() {
                updateTotals();
            }
        };
        editShipping.addTextChangedListener(moneyWatcher);
        editDiscount.addTextChangedListener(moneyWatcher);

        renderLines();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        if (customer != null) {
            outState.putLong(KEY_CUSTOMER_ID, customer.getId());
            outState.putString(KEY_CUSTOMER_NAME, customer.getName());
            outState.putString(KEY_CUSTOMER_PHONE, customer.getPhone());
            outState.putString(KEY_CUSTOMER_ADDRESS, customer.getAddress());
        }
        int n = lines.size();
        long[] ids = new long[n];
        String[] names = new String[n];
        String[] skus = new String[n];
        String[] colors = new String[n];
        String[] sizes = new String[n];
        long[] prices = new long[n];
        int[] stocks = new int[n];
        int[] qtys = new int[n];
        for (int i = 0; i < n; i++) {
            Line l = lines.get(i);
            ids[i] = l.variantId;
            names[i] = l.productName;
            skus[i] = l.sku;
            colors[i] = l.color;
            sizes[i] = l.size;
            prices[i] = l.price;
            stocks[i] = l.stock;
            qtys[i] = l.quantity;
        }
        outState.putLongArray(KEY_LINE_IDS, ids);
        outState.putStringArray(KEY_LINE_NAMES, names);
        outState.putStringArray(KEY_LINE_SKUS, skus);
        outState.putStringArray(KEY_LINE_COLORS, colors);
        outState.putStringArray(KEY_LINE_SIZES, sizes);
        outState.putLongArray(KEY_LINE_PRICES, prices);
        outState.putIntArray(KEY_LINE_STOCKS, stocks);
        outState.putIntArray(KEY_LINE_QTYS, qtys);
        outState.putBoolean(KEY_EDIT_LOADED, editLoaded);
    }

    private void restoreState(Bundle state) {
        if (state.getLong(KEY_CUSTOMER_ID, 0L) > 0) {
            customer = new CustomerItem(
                    state.getLong(KEY_CUSTOMER_ID),
                    state.getString(KEY_CUSTOMER_NAME, ""),
                    state.getString(KEY_CUSTOMER_PHONE, ""),
                    "",
                    state.getString(KEY_CUSTOMER_ADDRESS, ""),
                    "", 0);
        }
        editLoaded = state.getBoolean(KEY_EDIT_LOADED, false);
        long[] ids = state.getLongArray(KEY_LINE_IDS);
        String[] names = state.getStringArray(KEY_LINE_NAMES);
        String[] skus = state.getStringArray(KEY_LINE_SKUS);
        String[] colors = state.getStringArray(KEY_LINE_COLORS);
        String[] sizes = state.getStringArray(KEY_LINE_SIZES);
        long[] prices = state.getLongArray(KEY_LINE_PRICES);
        int[] stocks = state.getIntArray(KEY_LINE_STOCKS);
        int[] qtys = state.getIntArray(KEY_LINE_QTYS);
        if (ids == null || names == null || skus == null || colors == null || sizes == null
                || prices == null || stocks == null || qtys == null) {
            return;
        }
        for (int i = 0; i < ids.length; i++) {
            lines.add(new Line(ids[i], names[i], skus[i], colors[i], sizes[i],
                    prices[i], stocks[i], qtys[i]));
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (orderCall != null) {
            orderCall.cancel();
        }
        if (pickCall != null) {
            pickCall.cancel();
        }
        if (variantCall != null) {
            variantCall.cancel();
        }
    }

    // ---------- Khach hang ----------

    private void showCustomer() {
        if (customer == null) {
            textCustomerName.setText(R.string.oform_customer_none);
            textCustomerPhone.setVisibility(View.GONE);
            buttonPick.setText(R.string.oform_button_pick);
        } else {
            textCustomerName.setText(customer.getName());
            if (customer.getPhone().isEmpty()) {
                textCustomerPhone.setVisibility(View.GONE);
            } else {
                textCustomerPhone.setText(
                        getString(R.string.oform_customer_phone, customer.getPhone()));
                textCustomerPhone.setVisibility(View.VISIBLE);
            }
            buttonPick.setText(R.string.oform_button_change);
        }
    }

    /** Chon khach xong thi dien san nguoi nhan, so dien thoai, dia chi tu ho so khach. */
    private void selectCustomer(CustomerItem chosen) {
        customer = chosen;
        textCustomerError.setVisibility(View.GONE);
        showCustomer();
        editName.setText(chosen.getName());
        editPhone.setText(chosen.getPhone());
        editAddress.setText(chosen.getAddress());
        layoutName.setError(null);
        layoutPhone.setError(null);
        layoutAddress.setError(null);
    }

    private void showCustomerPicker() {
        final View view = getLayoutInflater().inflate(R.layout.dialog_pick_customer, null);
        final TextInputEditText editSearch = view.findViewById(R.id.edit_pick_search);
        final ListView list = view.findViewById(R.id.list_pick_customers);
        final TextView textState = view.findViewById(R.id.text_pick_state);
        final Button buttonNew = view.findViewById(R.id.button_pick_new);

        final List<CustomerItem> all = new ArrayList<>();
        final List<CustomerItem> shown = new ArrayList<>();
        final List<String> labels = new ArrayList<>();
        final boolean[] loaded = {false};
        final ArrayAdapter<String> adapter =
                new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, labels);
        list.setAdapter(adapter);

        // Loc theo ten (khong phan biet dau) hoac so dien thoai.
        final Runnable refilter = () -> {
            String key = normalize(editSearch.getText() == null
                    ? "" : editSearch.getText().toString());
            shown.clear();
            labels.clear();
            for (CustomerItem c : all) {
                if (key.isEmpty() || normalize(c.getName()).contains(key)
                        || c.getPhone().contains(key)) {
                    shown.add(c);
                    labels.add(c.getName() + " · " + c.getPhone());
                }
            }
            adapter.notifyDataSetChanged();
            if (loaded[0]) {
                textState.setText(R.string.oform_pick_empty);
                textState.setVisibility(shown.isEmpty() ? View.VISIBLE : View.GONE);
            }
        };

        editSearch.addTextChangedListener(new SimpleWatcher() {
            @Override
            void afterChanged() {
                refilter.run();
            }
        });

        final AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.oform_pick_title)
                .setView(view)
                .setNegativeButton(R.string.button_dialog_back, null)
                .create();

        list.setOnItemClickListener((AdapterView<?> parent, View v, int position, long id) -> {
            if (position >= 0 && position < shown.size()) {
                selectCustomer(shown.get(position));
                dialog.dismiss();
            }
        });

        buttonNew.setOnClickListener(v -> {
            dialog.dismiss();
            CustomerFormDialog.show(this, null, saved -> selectCustomer(saved));
        });

        // Dong hop thoai thi huy lenh tai danh sach dang chay.
        dialog.setOnDismissListener(d -> {
            if (pickCall != null) {
                pickCall.cancel();
            }
        });
        dialog.show();

        if (pickCall != null) {
            pickCall.cancel();
        }
        pickCall = ApiClient.getService().customers(null);
        pickCall.enqueue(new ApiCallback<List<CustomerResponse>>() {
            @Override
            public void onSuccess(List<CustomerResponse> body) {
                if (isDestroyed() || !dialog.isShowing()) {
                    return;
                }
                all.clear();
                if (body != null) {
                    for (CustomerResponse r : body) {
                        all.add(r.toItem());
                    }
                }
                loaded[0] = true;
                refilter.run();
            }

            @Override
            public void onError(int httpCode, String message) {
                if (isDestroyed() || !dialog.isShowing()) {
                    return;
                }
                textState.setText(message);
                textState.setVisibility(View.VISIBLE);
            }
        });
    }

    // ---------- San pham trong don ----------

    /** Ve lai toan bo danh sach dong san pham va tong tien. */
    private void renderLines() {
        linesContainer.removeAllViews();
        textLinesTitle.setText(getString(R.string.oform_lines_title, lines.size()));
        textLinesEmpty.setVisibility(lines.isEmpty() ? View.VISIBLE : View.GONE);

        for (final Line line : lines) {
            View row = getLayoutInflater().inflate(R.layout.item_order_form_line,
                    linesContainer, false);
            ((TextView) row.findViewById(R.id.text_ol_name)).setText(line.productName);
            ((TextView) row.findViewById(R.id.text_ol_variant)).setText(
                    getString(R.string.order_line_variant, line.sku, line.color, line.size));
            ((TextView) row.findViewById(R.id.text_ol_price_stock)).setText(
                    getString(R.string.oform_line_price_stock, MONEY.format(line.price), line.stock));
            ((TextView) row.findViewById(R.id.text_ol_qty)).setText(String.valueOf(line.quantity));
            ((TextView) row.findViewById(R.id.text_ol_total)).setText(
                    getString(R.string.order_line_total, MONEY.format(line.price * line.quantity)));

            row.findViewById(R.id.button_ol_minus).setOnClickListener(v -> {
                if (line.quantity > 1) {
                    line.quantity--;
                    renderLines();
                }
            });
            row.findViewById(R.id.button_ol_plus).setOnClickListener(v -> {
                if (line.quantity < line.maxQuantity()) {
                    line.quantity++;
                    renderLines();
                } else {
                    toastMaxQuantity(line);
                }
            });
            row.findViewById(R.id.text_ol_qty).setOnClickListener(v -> showQuantityDialog(line));
            row.findViewById(R.id.button_ol_remove).setOnClickListener(v -> {
                lines.remove(line);
                renderLines();
            });
            linesContainer.addView(row);
        }
        updateTotals();
    }

    private void toastMaxQuantity(Line line) {
        Toast.makeText(this, getString(R.string.oform_toast_max_qty,
                line.maxQuantity(), line.sku), Toast.LENGTH_SHORT).show();
    }

    /** Them mot bien the vao don; da co thi cong don them 1. */
    private void addVariant(VariantResponse v) {
        for (Line l : lines) {
            if (l.variantId == v.getId()) {
                if (l.quantity < l.maxQuantity()) {
                    l.quantity++;
                } else {
                    toastMaxQuantity(l);
                }
                renderLines();
                return;
            }
        }
        if (lines.size() >= MAX_LINES) {
            Toast.makeText(this, R.string.oform_toast_max_lines, Toast.LENGTH_SHORT).show();
            return;
        }
        lines.add(new Line(v.getId(), v.getProductName(), v.getSku(), v.getColor(), v.getSize(),
                v.getPriceValue(), v.getStockQuantity(), 1));
        textLinesError.setVisibility(View.GONE);
        renderLines();
    }

    /** Hop thoai chon bien the: chi liet ke bien the dang kinh doanh; het hang bi lam mo. */
    private void showVariantPicker() {
        final View view = getLayoutInflater().inflate(R.layout.dialog_pick_variant, null);
        final TextInputEditText editSearch = view.findViewById(R.id.edit_pickv_search);
        final ListView list = view.findViewById(R.id.list_pickv);
        final TextView textState = view.findViewById(R.id.text_pickv_state);

        final List<VariantResponse> all = new ArrayList<>();
        final List<VariantResponse> shown = new ArrayList<>();
        final boolean[] loaded = {false};

        final ArrayAdapter<VariantResponse> adapter = new ArrayAdapter<VariantResponse>(
                this, android.R.layout.simple_list_item_2, android.R.id.text1, shown) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                View row = super.getView(position, convertView, parent);
                VariantResponse v = getItem(position);
                TextView text1 = row.findViewById(android.R.id.text1);
                TextView text2 = row.findViewById(android.R.id.text2);
                if (v != null) {
                    text1.setText(v.getProductName() + " · " + v.getSku());
                    String price = MONEY.format(v.getPriceValue());
                    if (v.getStockQuantity() > 0) {
                        text2.setText(getString(R.string.oform_pickv_sub,
                                v.getColor(), v.getSize(), price, v.getStockQuantity()));
                    } else {
                        text2.setText(getString(R.string.oform_pickv_out,
                                v.getColor(), v.getSize(), price));
                    }
                    row.setAlpha(v.getStockQuantity() > 0 ? 1f : 0.45f);
                }
                return row;
            }

            @Override
            public boolean isEnabled(int position) {
                VariantResponse v = getItem(position);
                return v != null && v.getStockQuantity() > 0;
            }
        };
        list.setAdapter(adapter);

        // Loc theo ten san pham, SKU, mau, co (khong phan biet dau).
        final Runnable refilter = () -> {
            String key = normalize(editSearch.getText() == null
                    ? "" : editSearch.getText().toString());
            shown.clear();
            for (VariantResponse v : all) {
                if (key.isEmpty()
                        || normalize(v.getProductName()).contains(key)
                        || normalize(v.getSku()).contains(key)
                        || normalize(v.getColor()).contains(key)
                        || normalize(v.getSize()).contains(key)) {
                    shown.add(v);
                }
            }
            adapter.notifyDataSetChanged();
            if (loaded[0]) {
                textState.setText(R.string.oform_pickv_empty);
                textState.setVisibility(shown.isEmpty() ? View.VISIBLE : View.GONE);
            }
        };

        editSearch.addTextChangedListener(new SimpleWatcher() {
            @Override
            void afterChanged() {
                refilter.run();
            }
        });

        final AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.oform_pickv_title)
                .setView(view)
                .setNegativeButton(R.string.button_dialog_back, null)
                .create();

        list.setOnItemClickListener((AdapterView<?> parent, View v, int position, long id) -> {
            if (position >= 0 && position < shown.size()) {
                VariantResponse chosen = shown.get(position);
                if (chosen.getStockQuantity() > 0) {
                    addVariant(chosen);
                    dialog.dismiss();
                }
            }
        });

        dialog.setOnDismissListener(d -> {
            if (variantCall != null) {
                variantCall.cancel();
            }
        });
        dialog.show();

        if (variantCall != null) {
            variantCall.cancel();
        }
        // active = true: chi bien the dang kinh doanh; cac tham so null khong duoc gui.
        variantCall = ApiClient.getService().variants(null, null, true, null);
        variantCall.enqueue(new ApiCallback<List<VariantResponse>>() {
            @Override
            public void onSuccess(List<VariantResponse> body) {
                if (isDestroyed() || !dialog.isShowing()) {
                    return;
                }
                all.clear();
                if (body != null) {
                    all.addAll(body);
                }
                Collections.sort(all, (a, b) -> {
                    int byName = a.getProductName().compareToIgnoreCase(b.getProductName());
                    return byName != 0 ? byName : a.getSku().compareToIgnoreCase(b.getSku());
                });
                loaded[0] = true;
                refilter.run();
            }

            @Override
            public void onError(int httpCode, String message) {
                if (isDestroyed() || !dialog.isShowing()) {
                    return;
                }
                textState.setText(message);
                textState.setVisibility(View.VISIBLE);
            }
        });
    }

    /** Hop thoai go so luong truc tiep cho mot dong. */
    private void showQuantityDialog(final Line line) {
        final View form = getLayoutInflater().inflate(R.layout.dialog_quantity, null);
        final TextInputLayout layoutQty = form.findViewById(R.id.layout_qty);
        final TextInputEditText editQty = form.findViewById(R.id.edit_qty);
        final int max = line.maxQuantity();
        if (max < 1) {
            toastMaxQuantity(line);
            return;
        }
        layoutQty.setHint(getString(R.string.oform_qty_hint, max));
        editQty.setText(String.valueOf(line.quantity));
        if (editQty.getText() != null) {
            editQty.setSelection(editQty.getText().length());
        }

        final AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.oform_qty_title)
                .setView(form)
                .setPositiveButton(R.string.oform_qty_ok, null) // gan lai ben duoi
                .setNegativeButton(R.string.button_dialog_back, null)
                .create();
        dialog.show();

        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            layoutQty.setError(null);
            String text = editQty.getText() == null ? "" : editQty.getText().toString().trim();
            int value = 0;
            if (!text.isEmpty() && text.length() <= 9) {
                try {
                    value = Integer.parseInt(text);
                } catch (NumberFormatException e) {
                    value = 0;
                }
            }
            if (value < 1 || value > max) {
                layoutQty.setError(getString(R.string.oform_error_qty, max));
                return;
            }
            line.quantity = value;
            dialog.dismiss();
            renderLines();
        });
    }
    // ---------- Sua don nhap ----------

    private void failEdit(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
        finish();
    }

    /** Buoc 1: tai don can sua. Chi don Nhap moi sua duoc. */
    private void loadOrderForEdit() {
        setLoading(true);
        orderCall = ApiClient.getService().order(editOrderId);
        orderCall.enqueue(new ApiCallback<OrderResponse>() {
            @Override
            public void onSuccess(OrderResponse body) {
                if (isDestroyed()) {
                    return;
                }
                if (body == null) {
                    finish();
                    return;
                }
                if (!"DRAFT".equals(body.getStatus())) {
                    failEdit(getString(R.string.oform_edit_not_draft));
                    return;
                }
                loadVariantsForEdit(body);
            }

            @Override
            public void onError(int httpCode, String message) {
                if (!isDestroyed()) {
                    failEdit(message);
                }
            }
        });
    }

    /** Buoc 2: tai ton kho va gia hien tai cua tat ca bien the (ke ca bien the da ngung). */
    private void loadVariantsForEdit(final OrderResponse order) {
        variantCall = ApiClient.getService().variants(null, null, null, null);
        variantCall.enqueue(new ApiCallback<List<VariantResponse>>() {
            @Override
            public void onSuccess(List<VariantResponse> body) {
                if (isDestroyed()) {
                    return;
                }
                Map<Long, VariantResponse> byId = new HashMap<>();
                if (body != null) {
                    for (VariantResponse v : body) {
                        byId.put(v.getId(), v);
                    }
                }
                loadCustomerForEdit(order, byId);
            }

            @Override
            public void onError(int httpCode, String message) {
                if (!isDestroyed()) {
                    failEdit(message);
                }
            }
        });
    }

    /** Buoc 3: tai ho so khach de co so dien thoai, dia chi. Loi o buoc nay khong chan viec sua. */
    private void loadCustomerForEdit(final OrderResponse order,
                                     final Map<Long, VariantResponse> byId) {
        ApiClient.getService().customer(order.getCustomerId())
                .enqueue(new ApiCallback<CustomerResponse>() {
                    @Override
                    public void onSuccess(CustomerResponse body) {
                        if (isDestroyed()) {
                            return;
                        }
                        fillForEdit(order, byId, body == null ? null : body.toItem());
                    }

                    @Override
                    public void onError(int httpCode, String message) {
                        if (!isDestroyed()) {
                            fillForEdit(order, byId, null);
                        }
                    }
                });
    }

    /** Dien san man hinh tu don va du lieu hien tai cua bien the. */
    private void fillForEdit(OrderResponse order, Map<Long, VariantResponse> byId,
                             CustomerItem loadedCustomer) {
        customer = loadedCustomer != null ? loadedCustomer
                : new CustomerItem(order.getCustomerId(), order.getCustomerName(),
                "", "", "", "", 0);
        showCustomer();

        editName.setText(order.getReceiverName());
        editPhone.setText(order.getReceiverPhone());
        editAddress.setText(order.getShippingAddress());
        editShipping.setText(order.getShippingFee() > 0
                ? String.valueOf(order.getShippingFee()) : "");
        editDiscount.setText(order.getDiscountAmount() > 0
                ? String.valueOf(order.getDiscountAmount()) : "");
        editNote.setText(order.getNote());

        lines.clear();
        int priceChanged = 0;
        int problems = 0;
        for (OrderResponse.Item item : order.getItems()) {
            VariantResponse v = byId.get(item.getVariantId());
            long price;
            int stock;
            if (v == null) {
                price = item.getUnitPrice();
                stock = 0;
                problems++;
            } else {
                price = v.getPriceValue();
                stock = v.getStockQuantity();
                if (price != item.getUnitPrice()) {
                    priceChanged++;
                }
                if (!v.isActive() || item.getQuantity() > stock) {
                    problems++;
                }
            }
            lines.add(new Line(item.getVariantId(), item.getProductName(), item.getSku(),
                    item.getColor(), item.getSize(), price, stock, item.getQuantity()));
        }

        editLoaded = true;
        setLoading(false);
        renderLines();

        if (priceChanged > 0) {
            Toast.makeText(this, R.string.oform_edit_price_changed, Toast.LENGTH_LONG).show();
        }
        if (problems > 0) {
            Toast.makeText(this, R.string.oform_edit_problem, Toast.LENGTH_LONG).show();
        }
    }
    // ---------- Tong tien xem truoc ----------

    private long computeSubtotal() {
        long subtotal = 0L;
        for (Line l : lines) {
            subtotal += l.price * l.quantity;
        }
        return subtotal;
    }

    /** Doc so tien de tinh xem truoc: trong hoac sai thi 0; qua lon thi tra ve so rat lon. */
    private static long readMoneyQuiet(TextInputEditText edit) {
        String text = edit.getText() == null ? "" : edit.getText().toString().trim();
        if (text.isEmpty()) {
            return 0L;
        }
        if (text.length() > 15) {
            return Long.MAX_VALUE / 4;
        }
        try {
            return Long.parseLong(text);
        } catch (NumberFormatException e) {
            return 0L;
        }
    }

    private void updateTotals() {
        long subtotal = computeSubtotal();
        long shipping = readMoneyQuiet(editShipping);
        long discount = readMoneyQuiet(editDiscount);

        boolean shippingBig = shipping > MAX_SHIPPING;
        boolean discountBig = discount > MAX_DISCOUNT;
        boolean discountOver = !discountBig && discount > subtotal;

        layoutShipping.setError(shippingBig
                ? getString(R.string.oform_error_money_big, MONEY.format(MAX_SHIPPING)) : null);
        if (discountBig) {
            layoutDiscount.setError(
                    getString(R.string.oform_error_money_big, MONEY.format(MAX_DISCOUNT)));
        } else if (discountOver) {
            layoutDiscount.setError(getString(R.string.oform_error_discount_over));
        } else {
            layoutDiscount.setError(null);
        }

        textSubtotal.setText(getString(R.string.oform_subtotal, MONEY.format(subtotal)));
        textDiscountLine.setText(getString(R.string.oform_discount_line,
                discountBig ? "?" : MONEY.format(discount)));
        textShippingLine.setText(getString(R.string.oform_shipping_line,
                shippingBig ? "?" : MONEY.format(shipping)));

        if (shippingBig || discountBig || discountOver) {
            textTotal.setText(R.string.oform_total_invalid);
        } else {
            textTotal.setText(getString(R.string.oform_total,
                    MONEY.format(subtotal - discount + shipping)));
        }
    }

    // ---------- Tien ich ----------

    /** Bo dau tieng Viet va doi thanh chu thuong de tim kiem khong phan biet dau. */
    private static String normalize(String text) {
        String n = Normalizer.normalize(text == null ? "" : text, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "");
        return n.replace('đ', 'd').replace('Đ', 'D').toLowerCase(Locale.ROOT).trim();
    }

    private static String read(TextInputEditText edit) {
        return edit.getText() == null ? "" : edit.getText().toString().trim();
    }

    /** Tra ve so tien, 0 neu de trong, -1 neu sai (da hien loi). */
    private long readMoney(TextInputEditText edit, TextInputLayout layout, long max) {
        String text = read(edit);
        if (text.isEmpty()) {
            return 0L;
        }
        long value;
        try {
            value = text.length() > 15 ? max + 1 : Long.parseLong(text);
        } catch (NumberFormatException e) {
            layout.setError(getString(R.string.oform_error_money_invalid));
            return -1L;
        }
        if (value > max) {
            layout.setError(getString(R.string.oform_error_money_big, MONEY.format(max)));
            return -1L;
        }
        return value;
    }

    // ---------- Luu nhap (A2: chi kiem tra, chua gui len may chu) ----------

    private void onSaveClicked() {
        layoutName.setError(null);
        layoutPhone.setError(null);
        layoutAddress.setError(null);
        layoutShipping.setError(null);
        layoutDiscount.setError(null);
        layoutNote.setError(null);

        boolean valid = true;

        if (customer == null) {
            textCustomerError.setVisibility(View.VISIBLE);
            valid = false;
        } else {
            textCustomerError.setVisibility(View.GONE);
        }

        String name = read(editName);
        if (name.isEmpty()) {
            layoutName.setError(getString(R.string.oform_error_name_empty));
            valid = false;
        } else if (name.length() > MAX_NAME) {
            layoutName.setError(getString(R.string.oform_error_name_long));
            valid = false;
        }

        String phone = read(editPhone);
        if (!phone.isEmpty() && !RECEIVER_PHONE.matcher(phone).matches()) {
            layoutPhone.setError(getString(R.string.oform_error_phone_invalid));
            valid = false;
        }

        String address = read(editAddress);
        if (address.isEmpty()) {
            layoutAddress.setError(getString(R.string.oform_error_address_empty));
            valid = false;
        } else if (address.length() > MAX_ADDRESS) {
            layoutAddress.setError(getString(R.string.oform_error_address_long));
            valid = false;
        }

        // San pham: it nhat mot dong, so luong khong vuot ton da tai.
        if (lines.isEmpty()) {
            textLinesError.setText(R.string.oform_error_no_lines);
            textLinesError.setVisibility(View.VISIBLE);
            valid = false;
        } else {
            textLinesError.setVisibility(View.GONE);
            for (Line l : lines) {
                if (l.quantity > l.stock) {
                    textLinesError.setText(
                            getString(R.string.oform_error_line_stock, l.sku, l.stock));
                    textLinesError.setVisibility(View.VISIBLE);
                    valid = false;
                    break;
                }
            }
        }

        long shipping = readMoney(editShipping, layoutShipping, MAX_SHIPPING);
        long discount = readMoney(editDiscount, layoutDiscount, MAX_DISCOUNT);
        if (shipping < 0 || discount < 0) {
            valid = false;
        }
        long subtotal = computeSubtotal();
        if (discount >= 0 && discount > subtotal) {
            layoutDiscount.setError(getString(R.string.oform_error_discount_over));
            valid = false;
        }

        if (read(editNote).length() > MAX_NOTE) {
            layoutNote.setError(getString(R.string.oform_error_note_long));
            valid = false;
        }

        if (!valid) {
            return;
        }
        submitOrder(name, phone, address, read(editNote), shipping, discount);
    }

    private int saveLabel() {
        return editOrderId > 0 ? R.string.oform_button_save_edit : R.string.oform_button_save;
    }

    private void setSaving(boolean value) {
        saving = value;
        buttonSave.setEnabled(!value);
        buttonSave.setText(value ? R.string.oform_saving : saveLabel());
    }

    /** Khoa cac nut trong luc tai don de sua. */
    private void setLoading(boolean value) {
        buttonSave.setEnabled(!value && !saving);
        buttonPick.setEnabled(!value);
        findViewById(R.id.button_oform_add_line).setEnabled(!value);
        buttonSave.setText(value ? R.string.oform_loading : saveLabel());
    }

    /**
     * Gui POST /api/orders. May chu tu kiem tra gia, ton kho va tinh tong tien.
     * Don nhap khong tru kho. Khong huy lenh khi dong man hinh vi lenh co the da toi may chu.
     */
    private void submitOrder(String name, String phone, String address, String note,
                             long shipping, long discount) {
        if (saving || customer == null) {
            return;
        }
        List<OrderCreateRequest.Item> items = new ArrayList<>();
        for (Line l : lines) {
            items.add(new OrderCreateRequest.Item(l.variantId, l.quantity));
        }
        OrderCreateRequest request = new OrderCreateRequest(
                customer.getId(), name,
                phone.isEmpty() ? null : phone,
                address, shipping, discount,
                note.isEmpty() ? null : note,
                items);

        setSaving(true);
        Call<OrderResponse> call = editOrderId > 0
                ? ApiClient.getService().updateOrder(editOrderId, request)
                : ApiClient.getService().createOrder(request);
        call.enqueue(new ApiCallback<OrderResponse>() {
            @Override
            public void onSuccess(OrderResponse body) {
                if (isDestroyed()) {
                    return;
                }
                setSaving(false);
                if (body == null) {
                    finish();
                    return;
                }
                String code = body.getOrderCode().isEmpty()
                        ? "#" + body.getId() : body.getOrderCode();
                if (editOrderId > 0) {
                    // Sua xong: quay ve man hinh chi tiet (tu tai lai o onResume).
                    Toast.makeText(OrderFormActivity.this,
                            getString(R.string.oform_saved_edit, code),
                            Toast.LENGTH_SHORT).show();
                    finish();
                    return;
                }
                Toast.makeText(OrderFormActivity.this,
                        getString(R.string.oform_saved, code), Toast.LENGTH_SHORT).show();
                Intent intent = new Intent(OrderFormActivity.this, OrderDetailActivity.class);
                intent.putExtra(OrderDetailActivity.EXTRA_ORDER_ID, body.getId());
                startActivity(intent);
                finish();
            }

            @Override
            public void onError(int httpCode, String message) {
                if (isDestroyed()) {
                    return;
                }
                setSaving(false);
                showSaveError(httpCode, message);
            }
        });
    }

    /** Hien ly do may chu tu choi (hoac loi mang) trong hop thoai de doc du noi dung. */
    private void showSaveError(int httpCode, String message) {
        String text = message;
        if (httpCode == 409 && message.contains("tồn kho")) {
            text = message + "\n\n" + getString(R.string.oform_save_tip_stock);
        } else if (httpCode == 0) {
            text = message + "\n\n" + getString(R.string.oform_save_tip_network);
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.oform_save_error_title)
                .setMessage(text)
                .setPositiveButton(R.string.button_dialog_ok, null)
                .show();
    }
}

