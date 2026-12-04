package com.example.quanlydonhang;

import android.app.Activity;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import com.example.quanlydonhang.api.ApiCallback;
import com.example.quanlydonhang.api.ApiClient;
import com.example.quanlydonhang.api.DeleteResponse;
import com.example.quanlydonhang.api.StatusRequest;
import com.example.quanlydonhang.api.VariantCreateRequest;
import com.example.quanlydonhang.api.VariantResponse;
import com.example.quanlydonhang.api.VariantUpdateRequest;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.regex.Pattern;

import retrofit2.Call;

/** Hop thoai them hoac sua bien the, luu bang API. Luat kiem tra theo VariantCreateRequest. */
public final class VariantFormDialog {

    private static final int MAX_COLOR = 30;
    private static final int MAX_SIZE = 20;
    private static final int MAX_THRESHOLD = 100000;
    private static final long MAX_MONEY = 999_999_999_999L; // toi da 12 chu so
    private static final Pattern SKU_PATTERN = Pattern.compile("[A-Za-z0-9._-]{1,50}");

    /** Goi sau khi luu hoac xoa xong (de man hinh tai lai danh sach bien the). */
    public interface OnSaved {
        void onSaved();
    }

    private VariantFormDialog() {
    }

    private static String read(TextInputEditText edit) {
        return edit.getText() == null ? "" : edit.getText().toString().trim();
    }

    /** existing = null nghia la them moi cho san pham productId, khac null la sua bien the do. */
    public static void show(Activity activity, long productId, VariantItem existing,
                            OnSaved onSaved) {
        final View root = activity.getLayoutInflater().inflate(R.layout.dialog_variant, null);
        final TextInputLayout layoutSku = root.findViewById(R.id.layout_sku);
        final TextInputLayout layoutColor = root.findViewById(R.id.layout_color);
        final TextInputLayout layoutSize = root.findViewById(R.id.layout_size);
        final TextInputLayout layoutPrice = root.findViewById(R.id.layout_price);
        final TextInputLayout layoutCost = root.findViewById(R.id.layout_cost);
        final TextInputLayout layoutThreshold = root.findViewById(R.id.layout_threshold);
        final TextInputEditText editSku = root.findViewById(R.id.edit_sku);
        final TextInputEditText editColor = root.findViewById(R.id.edit_color);
        final TextInputEditText editSize = root.findViewById(R.id.edit_size);
        final TextInputEditText editPrice = root.findViewById(R.id.edit_price);
        final TextInputEditText editCost = root.findViewById(R.id.edit_cost);
        final TextInputEditText editThreshold = root.findViewById(R.id.edit_threshold);
        final MaterialSwitch switchActive = root.findViewById(R.id.switch_variant_active);
        final TextView textStockNote = root.findViewById(R.id.text_stock_note);
        final MaterialButton buttonDelete = root.findViewById(R.id.button_variant_delete);

        switchActive.setOnCheckedChangeListener((button, checked) ->
                switchActive.setText(checked ? R.string.status_on : R.string.status_off));

        final boolean editing = existing != null;
        if (editing) {
            editSku.setText(existing.getSku());
            editColor.setText(existing.getColor());
            editSize.setText(existing.getSize());
            editPrice.setText(String.valueOf(existing.getPrice()));
            if (existing.getCostPrice() != null) {
                editCost.setText(String.valueOf(existing.getCostPrice()));
            }
            editThreshold.setText(String.valueOf(existing.getLowStockThreshold()));
            switchActive.setChecked(existing.isActive());
            switchActive.setText(existing.isActive() ? R.string.status_on : R.string.status_off);
            textStockNote.setText(activity.getString(R.string.variant_form_stock_edit,
                    existing.getStockQuantity()));
        } else {
            switchActive.setChecked(true);
            switchActive.setText(R.string.status_on);
            textStockNote.setText(R.string.variant_form_stock_new);
        }

        // Nut Xoa chi hien khi dang sua mot bien the co san (hop thoai nay chi OWNER mo duoc).
        buttonDelete.setVisibility(editing ? View.VISIBLE : View.GONE);

        final AlertDialog dialog = new MaterialAlertDialogBuilder(activity)
                .setTitle(editing ? R.string.variant_dialog_edit_title
                        : R.string.variant_dialog_add_title)
                .setView(root)
                .setPositiveButton(R.string.button_save_variant, null) // gan lai ben duoi
                .setNegativeButton(R.string.button_cancel_variant, null)
                .create();
        dialog.show();

        // Dong hop thoai thi huy lan luu dang chay (neu co). Lan xoa khong dua vao day.
        final Call<?>[] running = new Call<?>[1];
        dialog.setOnDismissListener(d -> {
            if (running[0] != null) {
                running[0].cancel();
            }
        });

        final Button saveButton = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
        final Button cancelButton = dialog.getButton(AlertDialog.BUTTON_NEGATIVE);
        final boolean[] deleting = new boolean[1];

        // Nut Xoa: hoi xac nhan roi goi API.
        buttonDelete.setOnClickListener(v -> {
            if (!editing || deleting[0]) {
                return;
            }
            new MaterialAlertDialogBuilder(activity)
                    .setTitle(R.string.vdelete_title)
                    .setMessage(activity.getString(R.string.vdelete_message, existing.getSku()))
                    .setPositiveButton(R.string.vdelete_confirm, (d, which) ->
                            runDelete(activity, existing, dialog, saveButton, cancelButton,
                                    buttonDelete, deleting, onSaved))
                    .setNegativeButton(R.string.button_dialog_back, null)
                    .show();
        });

        // Gan lai nut Luu de khi du lieu sai thi hop thoai khong tu dong dong.
        saveButton.setOnClickListener(v -> {
            layoutSku.setError(null);
            layoutColor.setError(null);
            layoutSize.setError(null);
            layoutPrice.setError(null);
            layoutCost.setError(null);
            layoutThreshold.setError(null);

            final String sku = read(editSku);
            final String color = read(editColor);
            final String size = read(editSize);
            String priceText = read(editPrice);
            String costText = read(editCost);
            String thresholdText = read(editThreshold);

            boolean valid = true;

            if (sku.isEmpty()) {
                layoutSku.setError(activity.getString(R.string.error_sku_empty));
                valid = false;
            } else if (sku.length() > 50) {
                layoutSku.setError(activity.getString(R.string.error_sku_long));
                valid = false;
            } else if (!SKU_PATTERN.matcher(sku).matches()) {
                layoutSku.setError(activity.getString(R.string.error_sku_invalid));
                valid = false;
            }

            if (color.isEmpty()) {
                layoutColor.setError(activity.getString(R.string.error_color_empty));
                valid = false;
            } else if (color.length() > MAX_COLOR) {
                layoutColor.setError(activity.getString(R.string.error_color_long));
                valid = false;
            }

            if (size.isEmpty()) {
                layoutSize.setError(activity.getString(R.string.error_size_empty));
                valid = false;
            } else if (size.length() > MAX_SIZE) {
                layoutSize.setError(activity.getString(R.string.error_size_long));
                valid = false;
            }

            long parsedPrice = 0;
            try {
                parsedPrice = Long.parseLong(priceText);
            } catch (NumberFormatException e) {
                parsedPrice = 0;
            }
            if (parsedPrice < 1 || parsedPrice > MAX_MONEY) {
                layoutPrice.setError(activity.getString(R.string.error_price_invalid));
                valid = false;
            }
            final long price = parsedPrice;

            Long parsedCost = null; // de trong = chua nhap gia von
            if (!costText.isEmpty()) {
                try {
                    long cost = Long.parseLong(costText);
                    if (cost < 0 || cost > MAX_MONEY) {
                        layoutCost.setError(activity.getString(R.string.error_cost_invalid));
                        valid = false;
                    } else {
                        parsedCost = cost;
                    }
                } catch (NumberFormatException e) {
                    layoutCost.setError(activity.getString(R.string.error_cost_invalid));
                    valid = false;
                }
            }
            final Long costPrice = parsedCost;

            Integer parsedThreshold = null; // de trong = may chu dung mac dinh (them) hoac giu cu (sua)
            if (!thresholdText.isEmpty()) {
                try {
                    long parsed = Long.parseLong(thresholdText);
                    if (parsed < 0 || parsed > MAX_THRESHOLD) {
                        layoutThreshold.setError(
                                activity.getString(R.string.error_threshold_invalid));
                        valid = false;
                    } else {
                        parsedThreshold = (int) parsed;
                    }
                } catch (NumberFormatException e) {
                    layoutThreshold.setError(activity.getString(R.string.error_threshold_invalid));
                    valid = false;
                }
            }
            final Integer threshold = parsedThreshold;

            if (!valid) {
                return;
            }

            // Viec gui du lieu len may chu; duoc goi ngay, hoac sau khi nguoi dung xac nhan canh bao.
            final Runnable send = () -> {
                // Khoa nut trong luc luu de khong bam hai lan.
                saveButton.setEnabled(false);
                buttonDelete.setEnabled(false);
                saveButton.setText(R.string.products_saving);

                Call<VariantResponse> call = editing
                        ? ApiClient.getService().updateVariant(existing.getId(),
                        new VariantUpdateRequest(sku, color, size, price, costPrice, threshold))
                        : ApiClient.getService().createVariant(
                        new VariantCreateRequest(productId, sku, color, size, price,
                                costPrice, threshold));
                running[0] = call;

                call.enqueue(new ApiCallback<VariantResponse>() {
                    @Override
                    public void onSuccess(VariantResponse body) {
                        final boolean wanted = switchActive.isChecked();
                        final String savedSku = body == null ? "" : body.getSku();
                        if (body != null && body.isActive() != wanted) {
                            // May chu tach rieng trang thai: dung PATCH.
                            Call<VariantResponse> statusCall = ApiClient.getService()
                                    .setVariantStatus(body.getId(), new StatusRequest(wanted));
                            running[0] = statusCall;
                            statusCall.enqueue(new ApiCallback<VariantResponse>() {
                                @Override
                                public void onSuccess(VariantResponse statusBody) {
                                    finishSaved(savedSku);
                                }

                                @Override
                                public void onError(int httpCode, String message) {
                                    // Bien the da duoc luu; dong hop thoai de khong luu trung lan nua.
                                    Toast.makeText(activity,
                                            activity.getString(R.string.variant_status_failed, message),
                                            Toast.LENGTH_LONG).show();
                                    dialog.dismiss();
                                    onSaved.onSaved();
                                }
                            });
                        } else {
                            finishSaved(savedSku);
                        }
                    }

                    private void finishSaved(String savedSku) {
                        int messageId = editing
                                ? R.string.toast_variant_updated : R.string.toast_variant_added;
                        Toast.makeText(activity, activity.getString(messageId, savedSku),
                                Toast.LENGTH_SHORT).show();
                        dialog.dismiss();
                        onSaved.onSaved();
                    }

                    @Override
                    public void onError(int httpCode, String message) {
                        saveButton.setEnabled(true);
                        buttonDelete.setEnabled(true);
                        saveButton.setText(R.string.button_save_variant);
                        if (httpCode == 409 && message.contains("SKU")) {
                            layoutSku.setError(message);
                        } else if (httpCode == 409 && message.contains("cùng màu")) {
                            layoutColor.setError(message);
                        } else {
                            Toast.makeText(activity, message, Toast.LENGTH_LONG).show();
                        }
                    }
                });
            };

            // Ngung kinh doanh bien the con ton kho: canh bao truoc khi gui.
            boolean stopping = editing && existing.isActive() && !switchActive.isChecked();
            if (stopping && existing.getStockQuantity() > 0) {
                new MaterialAlertDialogBuilder(activity)
                        .setTitle(R.string.vstop_title)
                        .setMessage(activity.getString(R.string.vstop_message,
                                existing.getSku(), existing.getStockQuantity()))
                        .setPositiveButton(R.string.vstop_confirm, (d, which) -> send.run())
                        .setNegativeButton(R.string.button_dialog_back, null)
                        .show();
            } else {
                send.run();
            }
        });
    }

    /**
     * Goi DELETE /api/variants/{id}. May chu quyet dinh co xoa duoc hay khong.
     * Dang xoa thi khoa cac nut va khong cho dong hop thoai.
     */
    private static void runDelete(final Activity activity, VariantItem existing,
                                  final AlertDialog dialog, final Button saveButton,
                                  final Button cancelButton, final MaterialButton buttonDelete,
                                  final boolean[] deleting, final OnSaved onSaved) {
        if (deleting[0]) {
            return;
        }
        deleting[0] = true;
        dialog.setCancelable(false);
        saveButton.setEnabled(false);
        cancelButton.setEnabled(false);
        buttonDelete.setEnabled(false);
        buttonDelete.setText(R.string.vdelete_deleting);

        ApiClient.getService().deleteVariant(existing.getId())
                .enqueue(new ApiCallback<DeleteResponse>() {
                    @Override
                    public void onSuccess(DeleteResponse body) {
                        String text = body == null || body.getMessage() == null
                                ? activity.getString(R.string.vdelete_done) : body.getMessage();
                        Toast.makeText(activity, text, Toast.LENGTH_LONG).show();
                        if (activity.isDestroyed()) {
                            return;
                        }
                        dialog.dismiss();
                        onSaved.onSaved();
                    }

                    @Override
                    public void onError(int httpCode, String message) {
                        if (activity.isDestroyed()) {
                            return;
                        }
                        deleting[0] = false;
                        dialog.setCancelable(true);
                        saveButton.setEnabled(true);
                        cancelButton.setEnabled(true);
                        buttonDelete.setEnabled(true);
                        buttonDelete.setText(R.string.variant_delete);
                        if (httpCode == 404) {
                            // Bien the khong con ton tai (da bi xoa o noi khac): dong va tai lai.
                            Toast.makeText(activity, message, Toast.LENGTH_LONG).show();
                            dialog.dismiss();
                            onSaved.onSaved();
                            return;
                        }
                        new MaterialAlertDialogBuilder(activity)
                                .setTitle(R.string.vdelete_error_title)
                                .setMessage(message)
                                .setPositiveButton(R.string.button_dialog_ok, null)
                                .show();
                    }
                });
    }
}