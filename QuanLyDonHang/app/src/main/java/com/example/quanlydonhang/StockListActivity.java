package com.example.quanlydonhang;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.RadioGroup;
import android.content.Intent;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.quanlydonhang.api.SessionManager;
import com.example.quanlydonhang.api.StockAdjustRequest;
import com.example.quanlydonhang.api.ApiCallback;
import com.example.quanlydonhang.api.ApiClient;
import com.example.quanlydonhang.api.MovementResponse;
import com.example.quanlydonhang.api.StockImportRequest;
import com.example.quanlydonhang.api.StockLevelResponse;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;

public class StockListActivity extends AppCompatActivity {

    private static final int MIN_IMPORT = 1;
    private static final int MAX_IMPORT = 100000;
    private static final int MAX_STOCK = 1000000;
    private StockAdapter adapter;
    private RecyclerView recycler;
    private TextInputEditText editSearch;
    private TabLayout tabStock;
    private TextView textSummary;
    private TextView textEmpty;

    private Call<List<StockLevelResponse>> loadCall;
    private Call<MovementResponse> importCall;
    private Call<MovementResponse> adjustCall;
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_stock_list);

        // Thanh tieu de nam duoi thanh trang thai.
        final MaterialToolbar toolbar = findViewById(R.id.toolbar);
        final int toolbarTop = toolbar.getPaddingTop();
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.stock_root), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, 0, bars.right, bars.bottom);
            toolbar.setPadding(toolbar.getPaddingLeft(), toolbarTop + bars.top,
                    toolbar.getPaddingRight(), toolbar.getPaddingBottom());
            return insets;
        });

        // Nut mui ten quay lai tren thanh tieu de.
        toolbar.setNavigationOnClickListener(v -> finish());

        editSearch = findViewById(R.id.edit_search);
        tabStock = findViewById(R.id.tab_stock);
        textSummary = findViewById(R.id.text_summary);
        textEmpty = findViewById(R.id.text_empty);

        // Nut Lich su kho: chi OWNER thay (may chu cung chan STAFF).
        View buttonHistory = findViewById(R.id.button_history);
        boolean isOwner = SessionManager.getUser() != null
                && "OWNER".equals(SessionManager.getUser().getRole());
        buttonHistory.setVisibility(isOwner ? View.VISIBLE : View.GONE);
        buttonHistory.setOnClickListener(v ->
                startActivity(new Intent(StockListActivity.this, StockHistoryActivity.class)));

        recycler = findViewById(R.id.recycler_stock);
        recycler.setLayoutManager(new LinearLayoutManager(this));

        // Go chu vao o tim kiem thi loc lai danh sach.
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
        tabStock.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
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

    /** Chay moi khi man hinh hien ra: lay lai ton kho moi nhat tu may chu. */
    @Override
    protected void onResume() {
        super.onResume();
        loadData();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (loadCall != null) {
            loadCall.cancel();
        }
        // Khong huy importCall: lenh nhap kho co the da toi may chu.
    }

    private void loadData() {
        if (loadCall != null) {
            loadCall.cancel();
        }
        if (adapter == null) {
            textSummary.setText(R.string.stock_loading);
            textEmpty.setVisibility(View.GONE);
        }

        loadCall = ApiClient.getService().stockLevels(null, null, null, null);
        loadCall.enqueue(new ApiCallback<List<StockLevelResponse>>() {
            @Override
            public void onSuccess(List<StockLevelResponse> body) {
                List<StockItem> items = new ArrayList<>();
                if (body != null) {
                    for (StockLevelResponse r : body) {
                        items.add(r.toItem());
                    }
                }
                adapter = new StockAdapter(items, StockListActivity.this::showImportDialog);
                adapter.setOnAdjustListener(StockListActivity.this::showAdjustDialog);
                recycler.setAdapter(adapter);
                applyFilter(); // giu nguyen tu khoa tim kiem va tab dang chon
            }

            @Override
            public void onError(int httpCode, String message) {
                textSummary.setText(R.string.stock_load_failed);
                Toast.makeText(StockListActivity.this, message, Toast.LENGTH_LONG).show();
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
        boolean lowOnly = tabStock.getSelectedTabPosition() == 1; // 0 = Tat ca, 1 = Sap het hang
        int count = adapter.setFilter(keyword, lowOnly);
        textSummary.setText(getString(R.string.stock_summary, count, adapter.getShownTotalStock()));
        textEmpty.setText(R.string.stock_empty);
        textEmpty.setVisibility(count == 0 ? View.VISIBLE : View.GONE);
    }

    /** Doc so luong nhap; tra ve -1 neu rong, khong phai so hoac ngoai khoang cho phep. */
    private static int parseQuantity(String text) {
        try {
            long value = Long.parseLong(text.trim());
            if (value < MIN_IMPORT || value > MAX_IMPORT) {
                return -1;
            }
            return (int) value;
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    /** Hop thoai nhap hang cho mot bien the. */
    private void showImportDialog(StockItem variant) {
        final View form = getLayoutInflater().inflate(R.layout.dialog_import_stock, null);
        final TextInputLayout layoutQty = form.findViewById(R.id.layout_import_qty);
        final TextInputEditText editQty = form.findViewById(R.id.edit_import_qty);
        final TextView textAfter = form.findViewById(R.id.text_import_after);
        TextView textVariant = form.findViewById(R.id.text_import_variant);
        TextView textCurrent = form.findViewById(R.id.text_import_current);

        final int current = variant.getStockQuantity();

        textVariant.setText(getString(R.string.stock_dialog_variant,
                variant.getSku(), variant.getProductName(), variant.getColor(),
                variant.getSize()));
        textCurrent.setText(getString(R.string.stock_dialog_current, current));
        textAfter.setText(getString(R.string.stock_dialog_after, current));

        // Go so luong den dau thi hien ngay ton kho sau khi nhap den do (uoc tinh).
        editQty.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                int qty = parseQuantity(s.toString());
                textAfter.setText(getString(R.string.stock_dialog_after,
                        qty < 0 ? current : current + qty));
            }
        });

        final AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.stock_dialog_title)
                .setView(form)
                .setPositiveButton(R.string.button_import_stock, null) // gan lai ben duoi
                .setNegativeButton(R.string.button_cancel_variant, null)
                .create();
        dialog.show();

        final Button importButton = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
        final Button cancelButton = dialog.getButton(AlertDialog.BUTTON_NEGATIVE);

        // Gan lai nut de khi so luong sai thi hop thoai khong tu dong dong.
        importButton.setOnClickListener(v -> {
            layoutQty.setError(null);
            String text = editQty.getText() == null ? "" : editQty.getText().toString();
            final int qty = parseQuantity(text);
            if (qty < 0) {
                layoutQty.setError(getString(R.string.error_import_qty));
                return;
            }

            // Khoa nut va khong cho dong hop thoai trong luc gui, tranh nhap hai lan.
            importButton.setEnabled(false);
            cancelButton.setEnabled(false);
            dialog.setCancelable(false);
            importButton.setText(R.string.products_saving);

            importCall = ApiClient.getService().importStock(
                    new StockImportRequest(variant.getId(), qty, null));
            importCall.enqueue(new ApiCallback<MovementResponse>() {
                @Override
                public void onSuccess(MovementResponse body) {
                    if (isDestroyed()) {
                        return;
                    }
                    if (body != null) {
                        Toast.makeText(StockListActivity.this,
                                getString(R.string.toast_stock_imported, qty,
                                        body.getSku(), body.getQuantityAfter()),
                                Toast.LENGTH_SHORT).show();
                    }
                    dialog.dismiss();
                    loadData();
                }

                @Override
                public void onError(int httpCode, String message) {
                    if (isDestroyed()) {
                        return;
                    }
                    importButton.setEnabled(true);
                    cancelButton.setEnabled(true);
                    dialog.setCancelable(true);
                    importButton.setText(R.string.button_import_stock);
                    Toast.makeText(StockListActivity.this, message, Toast.LENGTH_LONG).show();
                }
            });
        });
    }

    // ---------------------------------------------------------------- DIEU CHINH TON KHO

    /** Doc so ton thuc te; tra ve -1 neu rong, khong phai so hoac ngoai 0 den 1000000. */
    private static int parseNewQuantity(String text) {
        try {
            long value = Long.parseLong(text.trim());
            if (value < 0 || value > MAX_STOCK) {
                return -1;
            }
            return (int) value;
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private static String readText(TextInputEditText edit) {
        return edit.getText() == null ? "" : edit.getText().toString();
    }

    /** Ma ly do gui len may chu, hoac null neu chua chon. */
    private static String reasonCode(int checkedId) {
        if (checkedId == R.id.radio_reason_stocktake) {
            return "STOCKTAKE";
        }
        if (checkedId == R.id.radio_reason_damaged) {
            return "DAMAGED";
        }
        if (checkedId == R.id.radio_reason_lost) {
            return "LOST";
        }
        if (checkedId == R.id.radio_reason_other) {
            return "OTHER";
        }
        return null;
    }

    /** Hop thoai dieu chinh ton kho cho mot bien the (OWNER va STAFF deu dung duoc). */
    private void showAdjustDialog(StockItem variant) {
        final View form = getLayoutInflater().inflate(R.layout.dialog_adjust_stock, null);
        final TextInputLayout layoutQty = form.findViewById(R.id.layout_adjust_qty);
        final TextInputEditText editQty = form.findViewById(R.id.edit_adjust_qty);
        final TextView textDiff = form.findViewById(R.id.text_adjust_diff);
        final RadioGroup radioReason = form.findViewById(R.id.radio_adjust_reason);
        final TextView textReasonError = form.findViewById(R.id.text_adjust_reason_error);
        final TextInputLayout layoutNote = form.findViewById(R.id.layout_adjust_note);
        final TextInputEditText editNote = form.findViewById(R.id.edit_adjust_note);
        final TextView textError = form.findViewById(R.id.text_adjust_error);
        TextView textVariant = form.findViewById(R.id.text_adjust_variant);
        TextView textCurrent = form.findViewById(R.id.text_adjust_current);

        final int current = variant.getStockQuantity();

        textVariant.setText(getString(R.string.stock_dialog_variant,
                variant.getSku(), variant.getProductName(), variant.getColor(),
                variant.getSize()));
        textCurrent.setText(getString(R.string.stock_dialog_current, current));
        textDiff.setText(R.string.adjust_diff_none);

        // Go so thuc te den dau thi hien ngay muc thay doi so voi ton hien tai.
        editQty.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                int qty = parseNewQuantity(s.toString());
                if (qty < 0) {
                    textDiff.setText(R.string.adjust_diff_none);
                } else {
                    textDiff.setText(getString(R.string.adjust_diff, qty - current, qty));
                }
            }
        });

        final AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.stock_adjust_title)
                .setView(form)
                .setPositiveButton(R.string.button_adjust_stock, null) // gan lai ben duoi
                .setNegativeButton(R.string.button_cancel_variant, null)
                .create();
        dialog.show();

        final Button adjustButton = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
        final Button cancelButton = dialog.getButton(AlertDialog.BUTTON_NEGATIVE);

        // Gan lai nut de khi du lieu sai thi hop thoai khong tu dong dong.
        adjustButton.setOnClickListener(v -> {
            layoutQty.setError(null);
            layoutNote.setError(null);
            textReasonError.setVisibility(View.GONE);
            textError.setVisibility(View.GONE);

            final int newQty = parseNewQuantity(readText(editQty));
            if (newQty < 0) {
                layoutQty.setError(getString(R.string.adjust_error_qty));
                return;
            }
            if (newQty == current) {
                layoutQty.setError(getString(R.string.adjust_error_same));
                return;
            }

            final String reason = reasonCode(radioReason.getCheckedRadioButtonId());
            if (reason == null) {
                textReasonError.setText(R.string.adjust_error_reason);
                textReasonError.setVisibility(View.VISIBLE);
                return;
            }
            if (newQty > current && ("DAMAGED".equals(reason) || "LOST".equals(reason))) {
                textReasonError.setText(R.string.adjust_error_decrease_only);
                textReasonError.setVisibility(View.VISIBLE);
                return;
            }

            final String note = readText(editNote).trim();
            if ("OTHER".equals(reason) && note.isEmpty()) {
                layoutNote.setError(getString(R.string.adjust_error_note_other));
                return;
            }

            // Khoa nut va khong cho dong hop thoai trong luc gui, tranh gui hai lan.
            adjustButton.setEnabled(false);
            cancelButton.setEnabled(false);
            dialog.setCancelable(false);
            adjustButton.setText(R.string.adjust_sending);

            adjustCall = ApiClient.getService().adjustStock(new StockAdjustRequest(
                    variant.getId(), newQty, reason, note.isEmpty() ? null : note));
            adjustCall.enqueue(new ApiCallback<MovementResponse>() {
                @Override
                public void onSuccess(MovementResponse body) {
                    if (body != null) {
                        Toast.makeText(getApplicationContext(),
                                getString(R.string.toast_stock_adjusted, body.getSku(),
                                        body.getQuantityChange(), body.getQuantityAfter()),
                                Toast.LENGTH_SHORT).show();
                    }
                    if (isDestroyed()) {
                        return;
                    }
                    dialog.dismiss();
                    loadData();
                }

                @Override
                public void onError(int httpCode, String message) {
                    if (isDestroyed()) {
                        return;
                    }
                    adjustButton.setEnabled(true);
                    cancelButton.setEnabled(true);
                    dialog.setCancelable(true);
                    adjustButton.setText(R.string.button_adjust_stock);
                    textError.setText(message);
                    textError.setVisibility(View.VISIBLE);
                }
            });
        });
    }
}