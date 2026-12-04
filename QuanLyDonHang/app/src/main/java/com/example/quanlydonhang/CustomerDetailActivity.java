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

import com.example.quanlydonhang.api.ApiCallback;
import com.example.quanlydonhang.api.ApiClient;
import com.example.quanlydonhang.api.CustomerDeleteResponse;
import com.example.quanlydonhang.api.CustomerResponse;
import com.example.quanlydonhang.api.SessionManager;
import com.example.quanlydonhang.api.UserInfo;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import retrofit2.Call;

public class CustomerDetailActivity extends AppCompatActivity {

    private long customerId;
    private CustomerItem customer;
    private Call<CustomerResponse> loadCall;

    private TextView textName;
    private TextView textPhone;
    private TextView textEmail;
    private TextView textAddress;
    private TextView textNote;
    private TextView textOrders;
    private MaterialButton buttonEdit;
    private MaterialButton buttonDelete;

    private boolean isOwner;
    private boolean deleting = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_customer_detail);

        // Thanh tieu de nam duoi thanh trang thai.
        final MaterialToolbar toolbar = findViewById(R.id.toolbar);
        final int toolbarTop = toolbar.getPaddingTop();
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.customer_detail_root),
                (v, insets) -> {
                    Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
                    v.setPadding(bars.left, 0, bars.right, bars.bottom);
                    toolbar.setPadding(toolbar.getPaddingLeft(), toolbarTop + bars.top,
                            toolbar.getPaddingRight(), toolbar.getPaddingBottom());
                    return insets;
                });
        toolbar.setNavigationOnClickListener(v -> finish());

        customerId = getIntent().getLongExtra("customerId", -1);
        if (customerId < 0) {
            finish();
            return;
        }

        // Vai tro khac OWNER coi la nhan vien. Viec chan that su nam o may chu (403).
        UserInfo user = SessionManager.getUser();
        isOwner = user != null && "OWNER".equals(user.getRole());

        textName = findViewById(R.id.text_detail_name);
        textPhone = findViewById(R.id.text_detail_phone);
        textEmail = findViewById(R.id.text_detail_email);
        textAddress = findViewById(R.id.text_detail_address);
        textNote = findViewById(R.id.text_detail_note);
        textOrders = findViewById(R.id.text_detail_orders);
        buttonEdit = findViewById(R.id.button_detail_edit);
        buttonDelete = findViewById(R.id.button_detail_delete);

        // Nut Sua: mo hop thoai sua, luu xong thi hien du lieu may chu tra ve.
        buttonEdit.setOnClickListener(v -> {
            if (customer != null && !deleting) {
                CustomerFormDialog.show(this, customer, saved -> {
                    customer = saved;
                    render();
                });
            }
        });

        // Nut Xoa: chi OWNER thay.
        buttonDelete.setVisibility(isOwner ? View.VISIBLE : View.GONE);
        buttonDelete.setOnClickListener(v -> askDelete());

        textName.setText(R.string.customers_loading);
        textPhone.setText("");
        textEmail.setText("");
        textAddress.setText("");
        textNote.setText("");
        textOrders.setText("");

        loadCall = ApiClient.getService().customer(customerId);
        loadCall.enqueue(new ApiCallback<CustomerResponse>() {
            @Override
            public void onSuccess(CustomerResponse body) {
                if (body == null) {
                    finish();
                    return;
                }
                customer = body.toItem();
                render();
            }

            @Override
            public void onError(int httpCode, String message) {
                Toast.makeText(CustomerDetailActivity.this, message, Toast.LENGTH_LONG).show();
                if (httpCode == 404) {
                    finish();
                } else {
                    textName.setText(R.string.customers_load_failed);
                }
            }
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Chi huy lan tai du lieu. Lan xoa la thao tac ghi nen khong huy giua chung.
        if (loadCall != null) {
            loadCall.cancel();
        }
    }

    /** Hien thong tin; truong trong thi ghi "Chua co". */
    private void render() {
        textName.setText(customer.getName());
        textPhone.setText(customer.getPhone());
        textEmail.setText(orNone(customer.getEmail()));
        textAddress.setText(orNone(customer.getAddress()));
        textNote.setText(orNone(customer.getNote()));
        textOrders.setText(R.string.cdetail_orders_unavailable);
    }

    private String orNone(String value) {
        return value.isEmpty() ? getString(R.string.cdetail_none) : value;
    }

    /** Hop thoai xac nhan truoc khi xoa. */
    private void askDelete() {
        if (customer == null || deleting) {
            return;
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.cdelete_title)
                .setMessage(getString(R.string.cdelete_message, customer.getName()))
                .setPositiveButton(R.string.cdelete_confirm, (dialog, which) -> runDelete())
                .setNegativeButton(R.string.button_dialog_back, null)
                .show();
    }

    private void setDeleting(boolean value) {
        deleting = value;
        buttonDelete.setEnabled(!value);
        buttonEdit.setEnabled(!value);
        buttonDelete.setText(value ? R.string.cdelete_deleting : R.string.cdetail_delete);
    }

    /** Goi DELETE /api/customers/{id}; may chu quyet dinh xoa han hay chi danh dau xoa. */
    private void runDelete() {
        if (deleting) {
            return;
        }
        setDeleting(true);
        ApiClient.getService().deleteCustomer(customerId)
                .enqueue(new ApiCallback<CustomerDeleteResponse>() {
                    @Override
                    public void onSuccess(CustomerDeleteResponse body) {
                        if (isDestroyed()) {
                            return;
                        }
                        String text = body == null || body.getMessage() == null
                                ? getString(R.string.cdelete_done) : body.getMessage();
                        Toast.makeText(CustomerDetailActivity.this, text, Toast.LENGTH_LONG).show();
                        finish();
                    }

                    @Override
                    public void onError(int httpCode, String message) {
                        if (isDestroyed()) {
                            return;
                        }
                        setDeleting(false);
                        if (httpCode == 404) {
                            // Khach khong con ton tai (da bi xoa o noi khac): quay ve danh sach.
                            Toast.makeText(CustomerDetailActivity.this, message,
                                    Toast.LENGTH_LONG).show();
                            finish();
                            return;
                        }
                        new MaterialAlertDialogBuilder(CustomerDetailActivity.this)
                                .setTitle(R.string.cdelete_error_title)
                                .setMessage(message)
                                .setPositiveButton(R.string.button_dialog_ok, null)
                                .show();
                    }
                });
    }
}