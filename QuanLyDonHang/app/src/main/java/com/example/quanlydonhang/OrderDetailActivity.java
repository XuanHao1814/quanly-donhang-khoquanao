package com.example.quanlydonhang;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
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
import com.example.quanlydonhang.api.ApiDates;
import com.example.quanlydonhang.api.OrderActionRequest;
import com.example.quanlydonhang.api.OrderCancelRequest;
import com.example.quanlydonhang.api.OrderResponse;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

import retrofit2.Call;

public class OrderDetailActivity extends AppCompatActivity {

    public static final String EXTRA_ORDER_ID = "order_id";

    private static final int MAX_REASON = 240; // theo OrderCancelRequest cua may chu
    private static final NumberFormat MONEY =
            NumberFormat.getIntegerInstance(Locale.forLanguageTag("vi-VN"));

    private long orderId;
    private OrderResponse order; // null cho den khi tai xong
    private Call<OrderResponse> loadCall;
    private boolean busy = false;

    private MaterialToolbar toolbar;
    private TextView textStatus;
    private TextView textCreated;
    private TextView textCustomerName;
    private TextView textCustomerPhone;
    private TextView textCustomerAddress;
    private TextView textLinesTitle;
    private TextView textTotal;
    private LinearLayout linesContainer;
    private LinearLayout historyContainer;
    private View actionBar;
    private MaterialButton buttonPrimary;
    private MaterialButton buttonCancel;
    private MaterialButton buttonEdit;
    private boolean reloadOnResume = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_order_detail);

        // Thanh tieu de nam duoi thanh trang thai.
        toolbar = findViewById(R.id.toolbar);
        final int toolbarTop = toolbar.getPaddingTop();
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.order_detail_root),
                (v, insets) -> {
                    Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
                    v.setPadding(bars.left, 0, bars.right, bars.bottom);
                    toolbar.setPadding(toolbar.getPaddingLeft(), toolbarTop + bars.top,
                            toolbar.getPaddingRight(), toolbar.getPaddingBottom());
                    return insets;
                });
        toolbar.setNavigationOnClickListener(v -> finish());

        orderId = getIntent().getLongExtra(EXTRA_ORDER_ID, 0L);
        if (orderId <= 0) {
            Toast.makeText(this, R.string.order_not_found, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        textStatus = findViewById(R.id.text_detail_status);
        textCreated = findViewById(R.id.text_detail_created);
        textCustomerName = findViewById(R.id.text_customer_name);
        textCustomerPhone = findViewById(R.id.text_customer_phone);
        textCustomerAddress = findViewById(R.id.text_customer_address);
        textLinesTitle = findViewById(R.id.text_lines_title);
        textTotal = findViewById(R.id.text_detail_total);
        linesContainer = findViewById(R.id.lines_container);
        historyContainer = findViewById(R.id.history_container);
        actionBar = findViewById(R.id.action_bar);
        buttonPrimary = findViewById(R.id.button_primary_action);
        buttonCancel = findViewById(R.id.button_cancel_order);
        buttonEdit = findViewById(R.id.button_edit_order);
        buttonEdit.setOnClickListener(v -> openEditForm());

        buttonPrimary.setOnClickListener(v -> askNextStep());
        buttonCancel.setOnClickListener(v -> showCancelDialog());

        toolbar.setTitle(getString(R.string.order_code, orderId));
        actionBar.setVisibility(View.GONE); // hien khi da tai xong don

        loadOrder();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (loadCall != null) {
            loadCall.cancel();
        }
        // Khong huy lenh doi trang thai: lenh co the da toi may chu.
    }
    @Override
    protected void onResume() {
        super.onResume();
        // Quay ve tu man hinh sua don thi tai lai don tu may chu.
        if (reloadOnResume) {
            reloadOnResume = false;
            loadOrder();
        }
    }

    /** Mo man hinh sua don nhap. Chi don Nhap moi sua duoc. */
    private void openEditForm() {
        if (order == null || busy || !OrderItem.DRAFT.equals(order.getStatus())) {
            return;
        }
        reloadOnResume = true;
        Intent intent = new Intent(this, OrderFormActivity.class);
        intent.putExtra(OrderFormActivity.EXTRA_ORDER_ID, orderId);
        startActivity(intent);
    }
    private void loadOrder() {
        if (loadCall != null) {
            loadCall.cancel();
        }
        loadCall = ApiClient.getService().order(orderId);
        loadCall.enqueue(new ApiCallback<OrderResponse>() {
            @Override
            public void onSuccess(OrderResponse body) {
                if (body == null) {
                    finish();
                    return;
                }
                order = body;
                render();
            }

            @Override
            public void onError(int httpCode, String message) {
                Toast.makeText(OrderDetailActivity.this, message, Toast.LENGTH_LONG).show();
                if (httpCode == 404) {
                    finish();
                }
            }
        });
    }

    /** Ve lai toan bo man hinh tu don hang vua tai. */
    private void render() {
        if (order == null) {
            return;
        }

        toolbar.setTitle(order.getOrderCode().isEmpty()
                ? getString(R.string.order_code, order.getId()) : order.getOrderCode());
        OrderAdapter.bindStatus(this, textStatus, order.getStatus());
        textCreated.setText(getString(R.string.order_created,
                ApiDates.display(order.getCreatedAt())));

        bindCustomer();
        bindLines();
        bindHistory();
        bindActions(order.getStatus());
    }

    private void bindCustomer() {
        textCustomerName.setText(order.getCustomerName());
        if (order.getReceiverPhone().isEmpty()) {
            textCustomerPhone.setText(R.string.order_customer_unknown);
        } else {
            textCustomerPhone.setText(getString(R.string.order_customer_phone,
                    order.getReceiverPhone()));
        }
        if (order.getShippingAddress().isEmpty()) {
            textCustomerAddress.setVisibility(View.GONE);
        } else {
            textCustomerAddress.setText(getString(R.string.order_customer_address,
                    order.getShippingAddress()));
            textCustomerAddress.setVisibility(View.VISIBLE);
        }
    }

    private void bindLines() {
        linesContainer.removeAllViews();
        List<OrderResponse.Item> lines = order.getItems();
        textLinesTitle.setText(getString(R.string.order_section_lines, lines.size()));

        for (OrderResponse.Item line : lines) {
            View view = getLayoutInflater().inflate(R.layout.item_order_line, linesContainer, false);
            ((TextView) view.findViewById(R.id.text_line_name)).setText(line.getProductName());
            ((TextView) view.findViewById(R.id.text_line_variant)).setText(
                    getString(R.string.order_line_variant,
                            line.getSku(), line.getColor(), line.getSize()));
            ((TextView) view.findViewById(R.id.text_line_qty_price)).setText(
                    getString(R.string.order_line_qty_price,
                            line.getQuantity(), MONEY.format(line.getUnitPrice())));
            ((TextView) view.findViewById(R.id.text_line_total)).setText(
                    getString(R.string.order_line_total,
                            MONEY.format(line.getUnitPrice() * line.getQuantity())));
            linesContainer.addView(view);
        }
        textTotal.setText(getString(R.string.order_total, MONEY.format(order.getTotalAmount())));
    }

    /** Lich su: moi nhat o tren (sap theo id giam dan). */
    private void bindHistory() {
        historyContainer.removeAllViews();
        List<OrderResponse.History> history = new ArrayList<>(order.getHistory());
        Collections.sort(history, (a, b) -> Long.compare(b.getId(), a.getId()));

        for (OrderResponse.History entry : history) {
            View view = getLayoutInflater().inflate(R.layout.item_order_history,
                    historyContainer, false);
            TextView status = view.findViewById(R.id.text_history_status);
            TextView time = view.findViewById(R.id.text_history_time);
            TextView note = view.findViewById(R.id.text_history_note);

            OrderAdapter.bindStatus(this, status, entry.getToStatus());
            String when = ApiDates.display(entry.getCreatedAt());
            time.setText(entry.getChangedByUsername().isEmpty()
                    ? when
                    : getString(R.string.order_history_time_by, when,
                    entry.getChangedByUsername()));
            if (entry.getNote().isEmpty()) {
                note.setVisibility(View.GONE);
            } else {
                note.setText(entry.getNote());
                note.setVisibility(View.VISIBLE);
            }
            historyContainer.addView(view);
        }
    }

    /** Buoc ke tiep trong quy trinh; null neu don da ket thuc. */
    private static String nextStatus(String status) {
        if (OrderItem.DRAFT.equals(status)) {
            return OrderItem.CONFIRMED;
        }
        if (OrderItem.CONFIRMED.equals(status)) {
            return OrderItem.SHIPPING;
        }
        if (OrderItem.SHIPPING.equals(status)) {
            return OrderItem.COMPLETED;
        }
        return null;
    }

    /** Duoc huy khi la Nhap, Da xac nhan hoac Dang giao. */
    private static boolean canCancel(String status) {
        return OrderItem.DRAFT.equals(status)
                || OrderItem.CONFIRMED.equals(status)
                || OrderItem.SHIPPING.equals(status);
    }

    private void bindActions(String status) {
        String next = nextStatus(status);
        buttonEdit.setVisibility(OrderItem.DRAFT.equals(status) ? View.VISIBLE : View.GONE);
        boolean cancelAllowed = canCancel(status);

        actionBar.setVisibility(next == null && !cancelAllowed ? View.GONE : View.VISIBLE);

        if (next == null) {
            buttonPrimary.setVisibility(View.GONE);
        } else {
            buttonPrimary.setVisibility(View.VISIBLE);
            if (OrderItem.CONFIRMED.equals(next)) {
                buttonPrimary.setText(R.string.order_action_confirm);
            } else if (OrderItem.SHIPPING.equals(next)) {
                buttonPrimary.setText(R.string.order_action_ship);
            } else {
                buttonPrimary.setText(R.string.order_action_complete);
            }
        }
        buttonCancel.setVisibility(cancelAllowed ? View.VISIBLE : View.GONE);
        setBusy(busy);
    }

    private void setBusy(boolean value) {
        busy = value;
        buttonPrimary.setEnabled(!value);
        buttonCancel.setEnabled(!value);
        buttonEdit.setEnabled(!value);
    }

    /** Hoi lai truoc khi chuyen sang buoc ke tiep. */
    private void askNextStep() {
        if (order == null || busy) {
            return;
        }
        final String next = nextStatus(order.getStatus());
        if (next == null) {
            return;
        }

        String title;
        int messageRes;
        if (OrderItem.CONFIRMED.equals(next)) {
            title = getString(R.string.dialog_confirm_title, orderId);
            messageRes = R.string.dialog_confirm_message;
        } else if (OrderItem.SHIPPING.equals(next)) {
            title = getString(R.string.dialog_ship_title, orderId);
            messageRes = R.string.dialog_ship_message;
        } else {
            title = getString(R.string.dialog_complete_title, orderId);
            messageRes = R.string.dialog_complete_message;
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle(title)
                .setMessage(messageRes)
                .setPositiveButton(R.string.button_dialog_ok, (dialog, which) -> {
                    OrderActionRequest request = new OrderActionRequest(null);
                    if (OrderItem.CONFIRMED.equals(next)) {
                        runAction(ApiClient.getService().confirmOrder(orderId, request),
                                R.string.toast_order_confirmed);
                    } else if (OrderItem.SHIPPING.equals(next)) {
                        runAction(ApiClient.getService().shipOrder(orderId, request),
                                R.string.toast_order_shipping);
                    } else {
                        runAction(ApiClient.getService().completeOrder(orderId, request),
                                R.string.toast_order_completed);
                    }
                })
                .setNegativeButton(R.string.button_dialog_back, null)
                .show();
    }

    /** Hop thoai huy don: bat buoc nhap ly do (toi da 240 ky tu). */
    private void showCancelDialog() {
        if (order == null || busy) {
            return;
        }

        final View form = getLayoutInflater().inflate(R.layout.dialog_cancel_order, null);
        final TextInputLayout layoutReason = form.findViewById(R.id.layout_cancel_reason);
        final TextInputEditText editReason = form.findViewById(R.id.edit_cancel_reason);
        TextView note = form.findViewById(R.id.text_cancel_note);
        note.setText(OrderItem.DRAFT.equals(order.getStatus())
                ? R.string.dialog_cancel_message_draft
                : R.string.dialog_cancel_message_stock);

        final AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(getString(R.string.dialog_cancel_title, orderId))
                .setView(form)
                .setPositiveButton(R.string.button_confirm_cancel_order, null) // gan lai ben duoi
                .setNegativeButton(R.string.button_dialog_back, null)
                .create();
        dialog.show();

        // Gan lai nut de khi chua nhap ly do thi hop thoai khong tu dong dong.
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            layoutReason.setError(null);
            String reason = editReason.getText() == null
                    ? "" : editReason.getText().toString().trim();
            if (reason.isEmpty()) {
                layoutReason.setError(getString(R.string.error_cancel_reason_empty));
                return;
            }
            if (reason.length() > MAX_REASON) {
                layoutReason.setError(getString(R.string.error_cancel_reason_long));
                return;
            }
            dialog.dismiss();
            runAction(ApiClient.getService().cancelOrder(orderId, new OrderCancelRequest(reason)),
                    R.string.toast_order_cancelled);
        });
    }

    /** Gui lenh doi trang thai len may chu; thanh cong thi ve lai man hinh bang don tra ve. */
    private void runAction(Call<OrderResponse> call, final int successMessage) {
        setBusy(true);
        call.enqueue(new ApiCallback<OrderResponse>() {
            @Override
            public void onSuccess(OrderResponse body) {
                if (isDestroyed()) {
                    return;
                }
                if (body != null) {
                    order = body;
                }
                setBusy(false);
                Toast.makeText(OrderDetailActivity.this,
                        getString(successMessage, orderId), Toast.LENGTH_SHORT).show();
                render();
            }

            @Override
            public void onError(int httpCode, String message) {
                if (isDestroyed()) {
                    return;
                }
                setBusy(false);
                Toast.makeText(OrderDetailActivity.this, message, Toast.LENGTH_LONG).show();
                if (httpCode == 409 || httpCode == 404) {
                    loadOrder(); // trang thai co the da bi thay doi o noi khac: tai lai cho dung
                }
            }
        });
    }
}