package com.example.quanlydonhang;

import android.app.Activity;
import android.util.Patterns;
import android.view.View;
import android.widget.Button;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import com.example.quanlydonhang.api.ApiCallback;
import com.example.quanlydonhang.api.ApiClient;
import com.example.quanlydonhang.api.CustomerRequest;
import com.example.quanlydonhang.api.CustomerResponse;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.regex.Pattern;

import retrofit2.Call;

/** Hop thoai them hoac sua khach hang, luu bang API. Luat kiem tra theo CustomerRequest va CustomerService. */
public final class CustomerFormDialog {

    private static final int MAX_NAME = 100;
    private static final int MAX_PHONE = 20;
    private static final int MAX_EMAIL = 100;
    private static final int MAX_ADDRESS = 255;
    private static final int MAX_NOTE = 255;

    // Giong may chu: 10 hoac 11 chu so, bat dau bang 0.
    private static final Pattern PHONE_PATTERN = Pattern.compile("0[0-9]{9,10}");

    /** Goi sau khi luu thanh cong (saved la khach do may chu tra ve). */
    public interface OnSaved {
        void onSaved(CustomerItem saved);
    }

    private CustomerFormDialog() {
    }

    private static String read(TextInputEditText edit) {
        return edit.getText() == null ? "" : edit.getText().toString().trim();
    }

    /**
     * Chuan hoa so dien thoai giong may chu: bo khoang trang, dau cham, gach ngang, ngoac;
     * doi +84 hoac 84 o dau thanh 0. Tra ve null neu khong hop le.
     */
    private static String normalizePhone(String raw) {
        String phone = raw.replaceAll("[\\s.\\-()]", "");
        if (phone.startsWith("+84")) {
            phone = "0" + phone.substring(3);
        } else if (phone.startsWith("84")) {
            phone = "0" + phone.substring(2);
        }
        return PHONE_PATTERN.matcher(phone).matches() ? phone : null;
    }

    /** existing = null nghia la them moi, khac null la sua khach do. */
    public static void show(Activity activity, CustomerItem existing, OnSaved onSaved) {
        final View form = activity.getLayoutInflater().inflate(R.layout.dialog_customer, null);
        final TextInputLayout layoutName = form.findViewById(R.id.layout_cform_name);
        final TextInputLayout layoutPhone = form.findViewById(R.id.layout_cform_phone);
        final TextInputLayout layoutEmail = form.findViewById(R.id.layout_cform_email);
        final TextInputLayout layoutAddress = form.findViewById(R.id.layout_cform_address);
        final TextInputLayout layoutNote = form.findViewById(R.id.layout_cform_note);
        final TextInputEditText editName = form.findViewById(R.id.edit_cform_name);
        final TextInputEditText editPhone = form.findViewById(R.id.edit_cform_phone);
        final TextInputEditText editEmail = form.findViewById(R.id.edit_cform_email);
        final TextInputEditText editAddress = form.findViewById(R.id.edit_cform_address);
        final TextInputEditText editNote = form.findViewById(R.id.edit_cform_note);

        if (existing != null) {
            editName.setText(existing.getName());
            editPhone.setText(existing.getPhone());
            editEmail.setText(existing.getEmail());
            editAddress.setText(existing.getAddress());
            editNote.setText(existing.getNote());
        }

        final AlertDialog dialog = new MaterialAlertDialogBuilder(activity)
                .setTitle(existing == null ? R.string.cform_add_title : R.string.cform_edit_title)
                .setView(form)
                .setPositiveButton(R.string.button_cform_save, null) // gan lai ben duoi
                .setNegativeButton(R.string.button_cancel_variant, null)
                .create();
        dialog.show();

        // Lan goi API dang chay (neu co); dong hop thoai thi huy.
        final Call<?>[] running = new Call<?>[1];
        dialog.setOnDismissListener(d -> {
            if (running[0] != null) {
                running[0].cancel();
            }
        });

        final Button saveButton = dialog.getButton(AlertDialog.BUTTON_POSITIVE);

        // Gan lai nut de khi du lieu sai thi hop thoai khong tu dong dong.
        saveButton.setOnClickListener(v -> {
            layoutName.setError(null);
            layoutPhone.setError(null);
            layoutEmail.setError(null);
            layoutAddress.setError(null);
            layoutNote.setError(null);

            String name = read(editName);
            String phone = read(editPhone);
            String email = read(editEmail);
            String address = read(editAddress);
            String note = read(editNote);

            boolean valid = true;

            if (name.isEmpty()) {
                layoutName.setError(activity.getString(R.string.cform_error_name_empty));
                valid = false;
            } else if (name.length() > MAX_NAME) {
                layoutName.setError(activity.getString(R.string.cform_error_name_long));
                valid = false;
            }

            // So dien thoai: trong, qua dai, sai dinh dang. Trung so do may chu kiem tra.
            String cleanPhone = "";
            if (phone.isEmpty()) {
                layoutPhone.setError(activity.getString(R.string.cform_error_phone_empty));
                valid = false;
            } else if (phone.length() > MAX_PHONE) {
                layoutPhone.setError(activity.getString(R.string.cform_error_phone_long));
                valid = false;
            } else {
                String normalized = normalizePhone(phone);
                if (normalized == null) {
                    layoutPhone.setError(activity.getString(R.string.cform_error_phone_invalid));
                    valid = false;
                } else {
                    cleanPhone = normalized;
                }
            }

            // Email khong bat buoc; neu co thi phai dung dinh dang.
            if (!email.isEmpty()) {
                if (email.length() > MAX_EMAIL) {
                    layoutEmail.setError(activity.getString(R.string.cform_error_email_long));
                    valid = false;
                } else if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                    layoutEmail.setError(activity.getString(R.string.cform_error_email_invalid));
                    valid = false;
                }
            }

            if (address.length() > MAX_ADDRESS) {
                layoutAddress.setError(activity.getString(R.string.cform_error_address_long));
                valid = false;
            }

            if (note.length() > MAX_NOTE) {
                layoutNote.setError(activity.getString(R.string.cform_error_note_long));
                valid = false;
            }

            if (!valid) {
                return;
            }

            // Khoa nut trong luc luu de khong bam hai lan.
            saveButton.setEnabled(false);
            saveButton.setText(R.string.cform_saving);

            final String finalName = name;
            CustomerRequest request = new CustomerRequest(name, cleanPhone, email, address, note);
            Call<CustomerResponse> call = existing == null
                    ? ApiClient.getService().createCustomer(request)
                    : ApiClient.getService().updateCustomer(existing.getId(), request);
            running[0] = call;

            call.enqueue(new ApiCallback<CustomerResponse>() {
                @Override
                public void onSuccess(CustomerResponse body) {
                    CustomerItem saved = body == null ? null : body.toItem();
                    int messageId = existing == null
                            ? R.string.cform_toast_added : R.string.cform_toast_updated;
                    String shownName = saved == null ? finalName : saved.getName();
                    Toast.makeText(activity, activity.getString(messageId, shownName),
                            Toast.LENGTH_SHORT).show();
                    dialog.dismiss();
                    if (saved != null) {
                        onSaved.onSaved(saved);
                    }
                }

                @Override
                public void onError(int httpCode, String message) {
                    saveButton.setEnabled(true);
                    saveButton.setText(R.string.button_cform_save);
                    if (httpCode == 409) {
                        // Trung so voi khach khac hoac khach da xoa: hien dung cau cua may chu.
                        String text = (message == null || message.isEmpty())
                                ? activity.getString(R.string.cform_error_phone_taken) : message;
                        layoutPhone.setError(text);
                    } else {
                        Toast.makeText(activity, message, Toast.LENGTH_LONG).show();
                    }
                }
            });
        });
    }
}