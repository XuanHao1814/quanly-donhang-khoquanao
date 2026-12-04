package com.example.quanlydonhang;

import android.view.LayoutInflater;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.quanlydonhang.api.ApiCallback;
import com.example.quanlydonhang.api.ApiClient;
import com.example.quanlydonhang.api.CategoryRequest;
import com.example.quanlydonhang.api.CategoryResponse;
import com.example.quanlydonhang.api.DeleteResponse;
import com.example.quanlydonhang.api.StatusRequest;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import retrofit2.Call;

/** Hop thoai them hoac sua danh muc (chi OWNER mo duoc man hinh nay). */
public final class CategoryFormDialog {

    private static final int MAX_NAME = 100;
    private static final int MAX_DESCRIPTION = 255;

    private static final int MODE_IDLE = 0;
    private static final int MODE_SAVING = 1;
    private static final int MODE_DELETING = 2;

    private final AppCompatActivity activity;
    private final CategoryResponse existing; // null = them moi
    private final boolean editing;
    private final Runnable onSaved;

    private AlertDialog dialog;
    private TextInputLayout layoutName;
    private TextInputLayout layoutDescription;
    private TextInputEditText editName;
    private TextInputEditText editDescription;
    private MaterialSwitch switchActive;
    private MaterialButton buttonSave;
    private MaterialButton buttonDelete;
    private MaterialButton buttonCancel;
    private boolean busy = false;

    /** existing = null la them danh muc moi, khac null la sua danh muc do. */
    public static void show(AppCompatActivity activity, CategoryResponse existing, Runnable onSaved) {
        new CategoryFormDialog(activity, existing, onSaved).open();
    }

    private CategoryFormDialog(AppCompatActivity activity, CategoryResponse existing,
                               Runnable onSaved) {
        this.activity = activity;
        this.existing = existing;
        this.editing = existing != null;
        this.onSaved = onSaved;
    }

    private void open() {
        View view = LayoutInflater.from(activity).inflate(R.layout.dialog_category, null);

        TextView textTitle = view.findViewById(R.id.text_cat_dialog_title);
        layoutName = view.findViewById(R.id.layout_cat_name);
        layoutDescription = view.findViewById(R.id.layout_cat_description);
        editName = view.findViewById(R.id.edit_cat_name);
        editDescription = view.findViewById(R.id.edit_cat_description);
        switchActive = view.findViewById(R.id.switch_cat_active);
        buttonSave = view.findViewById(R.id.button_cat_save);
        buttonDelete = view.findViewById(R.id.button_cat_delete);
        buttonCancel = view.findViewById(R.id.button_cat_cancel);

        textTitle.setText(editing ? R.string.cat_dialog_edit : R.string.cat_dialog_add);

        switchActive.setOnCheckedChangeListener((button, checked) ->
                switchActive.setText(checked ? R.string.status_on : R.string.status_off));

        if (editing) {
            editName.setText(existing.getName());
            editDescription.setText(existing.getDescription());
            switchActive.setVisibility(View.VISIBLE);
            switchActive.setChecked(existing.isActive());
            switchActive.setText(existing.isActive() ? R.string.status_on : R.string.status_off);
            buttonDelete.setVisibility(View.VISIBLE);
        }

        dialog = new MaterialAlertDialogBuilder(activity).setView(view).create();

        buttonCancel.setOnClickListener(v -> {
            if (!busy) {
                dialog.dismiss();
            }
        });
        buttonSave.setOnClickListener(v -> save());
        buttonDelete.setOnClickListener(v -> askDelete());

        dialog.show();
    }

    /** Khoa hoac mo cac nut theo trang thai dang luu / dang xoa. */
    private void setBusy(int mode) {
        busy = mode != MODE_IDLE;
        buttonSave.setEnabled(!busy);
        buttonSave.setText(mode == MODE_SAVING ? R.string.cat_saving : R.string.cat_save);
        buttonDelete.setEnabled(!busy);
        buttonDelete.setText(mode == MODE_DELETING ? R.string.cat_deleting : R.string.cat_delete);
        buttonCancel.setEnabled(!busy);
        switchActive.setEnabled(!busy);
        dialog.setCancelable(!busy);
    }

    // ---------------------------------------------------------------- LUU

    private void save() {
        if (busy) {
            return;
        }
        layoutName.setError(null);
        layoutDescription.setError(null);

        String name = editName.getText() == null ? "" : editName.getText().toString().trim();
        String description = editDescription.getText() == null
                ? "" : editDescription.getText().toString().trim();

        boolean valid = true;
        if (name.isEmpty()) {
            layoutName.setError(activity.getString(R.string.cat_error_name_empty));
            valid = false;
        } else if (name.length() > MAX_NAME) {
            layoutName.setError(activity.getString(R.string.cat_error_name_long));
            valid = false;
        }
        if (description.length() > MAX_DESCRIPTION) {
            layoutDescription.setError(activity.getString(R.string.cat_error_description_long));
            valid = false;
        }
        if (!valid) {
            return;
        }

        CategoryRequest request = new CategoryRequest(name, description);
        setBusy(MODE_SAVING);
        Call<CategoryResponse> call = editing
                ? ApiClient.getService().updateCategory(existing.getId(), request)
                : ApiClient.getService().createCategory(request);

        call.enqueue(new ApiCallback<CategoryResponse>() {
            @Override
            public void onSuccess(CategoryResponse body) {
                if (activity.isDestroyed()) {
                    return;
                }
                boolean wanted = switchActive.isChecked();
                if (editing && body != null && body.isActive() != wanted) {
                    changeStatus(wanted);
                } else {
                    finishSaved();
                }
            }

            @Override
            public void onError(int httpCode, String message) {
                if (activity.isDestroyed()) {
                    return;
                }
                setBusy(MODE_IDLE);
                if (httpCode == 404) {
                    // Danh muc da bi xoa o noi khac: bao roi dong hop thoai va tai lai danh sach.
                    Toast.makeText(activity.getApplicationContext(), message,
                            Toast.LENGTH_LONG).show();
                    dialog.dismiss();
                    onSaved.run();
                } else if (httpCode == 409 && message.contains("Tên danh mục")) {
                    layoutName.setError(message);
                } else {
                    Toast.makeText(activity.getApplicationContext(), message,
                            Toast.LENGTH_LONG).show();
                }
            }
        });
    }

    /** Doi trang thai Dang ban / Ngung ban bang PATCH (may chu tach rieng voi PUT). */
    private void changeStatus(boolean wanted) {
        ApiClient.getService().setCategoryStatus(existing.getId(), new StatusRequest(wanted))
                .enqueue(new ApiCallback<CategoryResponse>() {
                    @Override
                    public void onSuccess(CategoryResponse body) {
                        if (activity.isDestroyed()) {
                            return;
                        }
                        finishSaved();
                    }

                    @Override
                    public void onError(int httpCode, String message) {
                        if (activity.isDestroyed()) {
                            return;
                        }
                        Toast.makeText(activity.getApplicationContext(),
                                activity.getString(R.string.cat_status_failed, message),
                                Toast.LENGTH_LONG).show();
                        dialog.dismiss();
                        onSaved.run();
                    }
                });
    }

    private void finishSaved() {
        Toast.makeText(activity.getApplicationContext(), R.string.cat_toast_saved,
                Toast.LENGTH_SHORT).show();
        dialog.dismiss();
        onSaved.run();
    }

    // ---------------------------------------------------------------- XOA

    private void askDelete() {
        if (busy) {
            return;
        }
        new MaterialAlertDialogBuilder(activity)
                .setTitle(R.string.cat_delete_title)
                .setMessage(activity.getString(R.string.cat_delete_message, existing.getName()))
                .setNegativeButton(R.string.cat_delete_cancel, null)
                .setPositiveButton(R.string.cat_delete_confirm, (d, which) -> runDelete())
                .show();
    }

    private void runDelete() {
        if (busy) {
            return;
        }
        setBusy(MODE_DELETING);
        ApiClient.getService().deleteCategory(existing.getId())
                .enqueue(new ApiCallback<DeleteResponse>() {
                    @Override
                    public void onSuccess(DeleteResponse body) {
                        String message = body == null || body.getMessage() == null
                                ? activity.getString(R.string.cat_delete_confirm)
                                : body.getMessage();
                        Toast.makeText(activity.getApplicationContext(), message,
                                Toast.LENGTH_LONG).show();
                        if (!activity.isDestroyed()) {
                            dialog.dismiss();
                            onSaved.run();
                        }
                    }

                    @Override
                    public void onError(int httpCode, String message) {
                        if (activity.isDestroyed()) {
                            return;
                        }
                        if (httpCode == 404) {
                            Toast.makeText(activity.getApplicationContext(), message,
                                    Toast.LENGTH_LONG).show();
                            dialog.dismiss();
                            onSaved.run();
                            return;
                        }
                        setBusy(MODE_IDLE);
                        new MaterialAlertDialogBuilder(activity)
                                .setTitle(R.string.cat_delete_error_title)
                                .setMessage(message)
                                .setPositiveButton(R.string.cat_ok, null)
                                .show();
                    }
                });
    }
}