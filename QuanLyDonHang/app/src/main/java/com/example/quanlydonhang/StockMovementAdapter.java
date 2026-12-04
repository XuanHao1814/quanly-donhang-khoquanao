package com.example.quanlydonhang;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.quanlydonhang.api.MovementResponse;

import java.util.ArrayList;
import java.util.List;

/** Dua danh sach lich su kho vao RecyclerView (chi doc). */
public class StockMovementAdapter extends RecyclerView.Adapter<StockMovementAdapter.ViewHolder> {

    private final List<MovementResponse> items = new ArrayList<>();

    /** Thay toan bo danh sach bang du lieu moi tu may chu. */
    public void setItems(List<MovementResponse> newItems) {
        items.clear();
        if (newItems != null) {
            items.addAll(newItems);
        }
        notifyDataSetChanged();
    }

    private static int labelRes(String type) {
        switch (type) {
            case "IMPORT":
                return R.string.history_label_import;
            case "EXPORT_MANUAL":
                return R.string.history_label_manual;
            case "ADJUSTMENT":
                return R.string.history_label_adjust;
            case "EXPORT_ORDER":
                return R.string.history_label_sale;
            case "RETURN_ORDER":
                return R.string.history_label_return;
            default:
                return 0;
        }
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_stock_movement, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        MovementResponse item = items.get(position);
        Context context = holder.itemView.getContext();

        holder.textTime.setText(item.getCreatedAtText());

        int label = labelRes(item.getMovementType());
        if (label == 0) {
            holder.textType.setText(item.getMovementType());
        } else {
            holder.textType.setText(label);
        }

        holder.textVariant.setText(context.getString(R.string.stock_dialog_variant,
                item.getSku(), item.getProductName(), item.getColor(), item.getSize()));

        int change = item.getQuantityChange();
        holder.textChange.setText(change > 0 ? "+" + change : String.valueOf(change));
        holder.textChange.setTextColor(ContextCompat.getColor(context,
                change >= 0 ? R.color.secondary : R.color.danger));
        holder.textQty.setText(context.getString(R.string.history_qty,
                item.getQuantityBefore(), item.getQuantityAfter()));

        String note = item.getNote();
        holder.textNote.setText(note);
        holder.textNote.setVisibility(note.isEmpty() ? View.GONE : View.VISIBLE);

        holder.textUser.setText(context.getString(R.string.history_by,
                item.getCreatedByUsername()));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView textTime;
        final TextView textType;
        final TextView textVariant;
        final TextView textChange;
        final TextView textQty;
        final TextView textNote;
        final TextView textUser;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            textTime = itemView.findViewById(R.id.text_move_time);
            textType = itemView.findViewById(R.id.text_move_type);
            textVariant = itemView.findViewById(R.id.text_move_variant);
            textChange = itemView.findViewById(R.id.text_move_change);
            textQty = itemView.findViewById(R.id.text_move_qty);
            textNote = itemView.findViewById(R.id.text_move_note);
            textUser = itemView.findViewById(R.id.text_move_user);
        }
    }
}