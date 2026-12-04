package com.example.quanlydonhang;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.quanlydonhang.api.CategoryResponse;

import java.util.ArrayList;
import java.util.List;

public class CategoryAdapter extends RecyclerView.Adapter<CategoryAdapter.ViewHolder> {

    public interface OnItemClickListener {
        void onItemClick(CategoryResponse item);
    }

    private final List<CategoryResponse> items = new ArrayList<>();
    private final OnItemClickListener listener;

    public CategoryAdapter(OnItemClickListener listener) {
        this.listener = listener;
    }

    /** Thay toan bo danh sach bang du lieu moi tu may chu. */
    public void setItems(List<CategoryResponse> newItems) {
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
                .inflate(R.layout.item_category, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        CategoryResponse item = items.get(position);
        Context context = holder.itemView.getContext();

        holder.textName.setText(item.getName());
        String description = item.getDescription();
        holder.textDescription.setText(description == null || description.trim().isEmpty()
                ? context.getString(R.string.cat_no_description) : description);

        if (item.isActive()) {
            holder.textStatus.setText(R.string.status_on);
            holder.textStatus.setBackgroundResource(R.drawable.bg_status_on);
            holder.textStatus.setTextColor(ContextCompat.getColor(context, R.color.status_on_text));
        } else {
            holder.textStatus.setText(R.string.status_off);
            holder.textStatus.setBackgroundResource(R.drawable.bg_status_off);
            holder.textStatus.setTextColor(ContextCompat.getColor(context, R.color.status_off_text));
        }

        holder.itemView.setOnClickListener(v -> {
            int pos = holder.getAdapterPosition();
            if (pos != RecyclerView.NO_POSITION) {
                listener.onItemClick(items.get(pos));
            }
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView textName;
        final TextView textStatus;
        final TextView textDescription;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            textName = itemView.findViewById(R.id.text_cat_name);
            textStatus = itemView.findViewById(R.id.text_cat_status);
            textDescription = itemView.findViewById(R.id.text_cat_description);
        }
    }
}