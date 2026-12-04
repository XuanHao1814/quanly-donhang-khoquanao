package com.example.quanlydonhang;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;

/** Dua danh sach tai khoan vao RecyclerView. */
public class StaffAdapter extends RecyclerView.Adapter<StaffAdapter.ViewHolder> {

    public interface Listener {
        void onToggleActive(StaffItem item);

        void onResetPassword(StaffItem item);
    }

    private final List<StaffItem> items = new ArrayList<>();
    private final Listener listener;

    public StaffAdapter(List<StaffItem> items, Listener listener) {
        this.items.addAll(items);
        this.listener = listener;
    }

    /** Thay toan bo danh sach bang du lieu moi tu may chu. */
    public void setItems(List<StaffItem> newItems) {
        items.clear();
        if (newItems != null) {
            items.addAll(newItems);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_staff, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        StaffItem item = items.get(position);
        Context context = holder.itemView.getContext();

        holder.textName.setText(item.getFullName());
        holder.textUsername.setText(context.getString(R.string.staff_username_line,
                item.getUsername()));
        holder.textRole.setText(item.isOwner() ? R.string.role_owner : R.string.role_staff);

        if (item.isActive()) {
            holder.textStatus.setText(R.string.staff_active);
            holder.textStatus.setBackgroundResource(R.drawable.bg_status_on);
            holder.textStatus.setTextColor(ContextCompat.getColor(context, R.color.status_on_text));
        } else {
            holder.textStatus.setText(R.string.staff_locked);
            holder.textStatus.setBackgroundResource(R.drawable.bg_status_off);
            holder.textStatus.setTextColor(ContextCompat.getColor(context, R.color.status_off_text));
        }


        // Tai khoan OWNER khong co nut khoa va dat lai mat khau.
        if (item.isOwner()) {
            holder.actions.setVisibility(View.GONE);
            holder.textOwnerNote.setVisibility(View.VISIBLE);
        } else {
            holder.actions.setVisibility(View.VISIBLE);
            holder.textOwnerNote.setVisibility(View.GONE);
            holder.buttonToggle.setText(item.isActive()
                    ? R.string.staff_action_lock : R.string.staff_action_unlock);
            holder.buttonToggle.setTextColor(ContextCompat.getColor(context,
                    item.isActive() ? R.color.danger : R.color.secondary));
            holder.buttonToggle.setOnClickListener(v -> {
                int pos = holder.getAdapterPosition();
                if (pos != RecyclerView.NO_POSITION) {
                    listener.onToggleActive(items.get(pos));
                }
            });
            holder.buttonReset.setOnClickListener(v -> {
                int pos = holder.getAdapterPosition();
                if (pos != RecyclerView.NO_POSITION) {
                    listener.onResetPassword(items.get(pos));
                }
            });
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView textName;
        final TextView textStatus;
        final TextView textUsername;
        final TextView textRole;

        final TextView textOwnerNote;
        final View actions;
        final MaterialButton buttonReset;
        final MaterialButton buttonToggle;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            textName = itemView.findViewById(R.id.text_staff_name);
            textStatus = itemView.findViewById(R.id.text_staff_status);
            textUsername = itemView.findViewById(R.id.text_staff_username);
            textRole = itemView.findViewById(R.id.text_staff_role);

            textOwnerNote = itemView.findViewById(R.id.text_staff_owner_note);
            actions = itemView.findViewById(R.id.staff_actions);
            buttonReset = itemView.findViewById(R.id.button_staff_reset);
            buttonToggle = itemView.findViewById(R.id.button_staff_toggle);
        }
    }
}