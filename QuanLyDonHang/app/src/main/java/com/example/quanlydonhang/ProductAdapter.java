package com.example.quanlydonhang;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import java.text.Normalizer;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ProductAdapter extends RecyclerView.Adapter<ProductAdapter.ViewHolder> {

    public static final int FILTER_ALL = 0;
    public static final int FILTER_ACTIVE = 1;
    public static final int FILTER_INACTIVE = 2;

    public interface OnItemClickListener {
        void onItemClick(ProductItem item);
    }

    private static final NumberFormat MONEY =
            NumberFormat.getIntegerInstance(Locale.forLanguageTag("vi-VN"));

    private final List<ProductItem> allItems = new ArrayList<>();
    private final List<ProductItem> shownItems = new ArrayList<>();
    private final OnItemClickListener listener;

    public ProductAdapter(List<ProductItem> items, OnItemClickListener listener) {
        this.allItems.addAll(items);
        this.listener = listener;
        setFilter("", FILTER_ALL);
    }

    /**
     * Chuan hoa de tim kiem khong phan biet hoa thuong va dau:
     * "Áo" va "ao" deu thanh "ao"; chu "đ" thanh "d".
     */
    private static String normalize(String text) {
        if (text == null) {
            return "";
        }
        String lower = text.trim().toLowerCase(Locale.ROOT);
        String decomposed = Normalizer.normalize(lower, Normalizer.Form.NFD);
        String withoutMarks = decomposed.replaceAll("\\p{M}+", "");
        return withoutMarks.replace('đ', 'd');
    }

    /** Loc theo tu khoa va trang thai. Tra ve so san pham dang hien. */
    public int setFilter(String keyword, int statusFilter) {
        String key = normalize(keyword);
        shownItems.clear();
        for (ProductItem item : allItems) {
            boolean matchText = key.isEmpty()
                    || normalize(item.getName()).contains(key)
                    || normalize(item.getCategoryName()).contains(key);
            boolean matchStatus = statusFilter == FILTER_ALL
                    || (statusFilter == FILTER_ACTIVE && item.isActive())
                    || (statusFilter == FILTER_INACTIVE && !item.isActive());
            if (matchText && matchStatus) {
                shownItems.add(item);
            }
        }
        notifyDataSetChanged();
        return shownItems.size();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_product, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        ProductItem item = shownItems.get(position);
        Context context = holder.itemView.getContext();

        holder.textName.setText(item.getName());
        holder.textCategory.setText(item.getCategoryName());

        String min = MONEY.format(item.getMinPrice());
        String max = MONEY.format(item.getMaxPrice());
        if (item.getMinPrice() == item.getMaxPrice()) {
            holder.textPrice.setText(context.getString(R.string.price_single, min));
        } else {
            holder.textPrice.setText(context.getString(R.string.price_range, min, max));
        }

        boolean hasStock = item.getTotalStock() > 0;
        String stockText = hasStock
                ? context.getString(R.string.product_stock, item.getTotalStock())
                : context.getString(R.string.product_out_of_stock);
        holder.textInfo.setText(context.getString(R.string.product_variant_count,
                item.getVariantCount()) + " · " + stockText);
        holder.textInfo.setTextColor(ContextCompat.getColor(context,
                hasStock ? R.color.text_secondary : R.color.danger));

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
                listener.onItemClick(shownItems.get(pos));
            }
        });
    }

    @Override
    public int getItemCount() {
        return shownItems.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView textName;
        final TextView textStatus;
        final TextView textCategory;
        final TextView textPrice;
        final TextView textInfo;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            textName = itemView.findViewById(R.id.text_name);
            textStatus = itemView.findViewById(R.id.text_status);
            textCategory = itemView.findViewById(R.id.text_category);
            textPrice = itemView.findViewById(R.id.text_price);
            textInfo = itemView.findViewById(R.id.text_info);
        }
    }
}