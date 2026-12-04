package com.example.quanlydonhang;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import com.google.android.material.button.MaterialButton;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Dua danh sach ton kho theo bien the vao RecyclerView, loc theo tu khoa va canh bao. */
public class StockAdapter extends RecyclerView.Adapter<StockAdapter.ViewHolder> {

    public interface OnItemClickListener {
        void onItemClick(StockItem item);
    }

    private final List<StockItem> all;
    private final List<StockItem> shown = new ArrayList<>();
    private final OnItemClickListener listener;
    private OnItemClickListener adjustListener;
    public StockAdapter(List<StockItem> items, OnItemClickListener listener) {
        this.all = new ArrayList<>(items);
        this.shown.addAll(items);
        this.listener = listener;
    }

    /** Dat ham xu ly nut "Dieu chinh ton". Chua dat thi nut bi an. */
    public void setOnAdjustListener(OnItemClickListener adjustListener) {
        this.adjustListener = adjustListener;
        notifyDataSetChanged();
    }

    /** Bo dau, doi chu thuong de tim kiem khong phan biet dau. */
    private static String normalize(String text) {
        if (text == null) {
            return "";
        }
        String lower = text.toLowerCase(Locale.ROOT).replace('đ', 'd');
        String decomposed = Normalizer.normalize(lower, Normalizer.Form.NFD);
        return decomposed.replaceAll("\\p{M}", "");
    }

    /** Sap het hang: dang ban va ton kho nho hon hoac bang nguong (cung quy tac voi API). */
    private static boolean isLow(StockItem item) {
        return item.isActive() && item.isLowStock();
    }

    /** Loc theo tu khoa va (tuy chon) chi lay bien the sap het hang. Tra ve so bien the con lai. */
    public int setFilter(String keyword, boolean lowOnly) {
        String key = normalize(keyword).trim();
        shown.clear();
        for (StockItem item : all) {
            boolean lowOk = !lowOnly || isLow(item);
            boolean keyOk = key.isEmpty()
                    || normalize(item.getSku()).contains(key)
                    || normalize(item.getColor()).contains(key)
                    || normalize(item.getProductName()).contains(key);
            if (lowOk && keyOk) {
                shown.add(item);
            }
        }
        notifyDataSetChanged();
        return shown.size();
    }

    /** Tong ton kho cua cac bien the dang hien thi. */
    public int getShownTotalStock() {
        int total = 0;
        for (StockItem item : shown) {
            total += item.getStockQuantity();
        }
        return total;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_stock, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        StockItem item = shown.get(position);
        Context context = holder.itemView.getContext();

        holder.textProduct.setText(item.getProductName());
        // Ghep SKU vao dau dong mau, co.
        holder.textVariant.setText(item.getSku() + " · "
                + context.getString(R.string.variant_color_size, item.getColor(), item.getSize()));
        holder.textThreshold.setText(context.getString(R.string.stock_threshold,
                item.getLowStockThreshold()));

        holder.textQty.setText(String.valueOf(item.getStockQuantity()));
        boolean low = isLow(item);
        holder.textQty.setTextColor(ContextCompat.getColor(context,
                low ? R.color.danger : R.color.text_primary));
        // Ton bang 0 la "Het hang"; con hang nhung duoi nguong la "Sap het hang".
        holder.textFlag.setText(item.getStockQuantity() == 0
                ? R.string.product_out_of_stock : R.string.variant_low);
        holder.textFlag.setVisibility(low ? View.VISIBLE : View.GONE);
        holder.textInactive.setVisibility(item.isActive() ? View.GONE : View.VISIBLE);

        holder.itemView.setOnClickListener(v -> {
            int pos = holder.getAdapterPosition();
            if (pos != RecyclerView.NO_POSITION) {
                listener.onItemClick(shown.get(pos));
            }
        });

        if (adjustListener == null) {
            holder.buttonAdjust.setVisibility(View.GONE);
        } else {
            holder.buttonAdjust.setVisibility(View.VISIBLE);
            holder.buttonAdjust.setOnClickListener(v -> {
                int pos = holder.getAdapterPosition();
                if (pos != RecyclerView.NO_POSITION) {
                    adjustListener.onItemClick(shown.get(pos));
                }
            });
        }
    }

    @Override
    public int getItemCount() {
        return shown.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView textProduct;
        final TextView textVariant;
        final TextView textThreshold;
        final TextView textFlag;
        final TextView textInactive;
        final TextView textQty;
        final MaterialButton buttonAdjust;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            textProduct = itemView.findViewById(R.id.text_stock_product);
            textVariant = itemView.findViewById(R.id.text_stock_variant);
            textThreshold = itemView.findViewById(R.id.text_stock_threshold);
            textFlag = itemView.findViewById(R.id.text_stock_flag);
            textInactive = itemView.findViewById(R.id.text_stock_inactive);
            textQty = itemView.findViewById(R.id.text_stock_qty);
            buttonAdjust = itemView.findViewById(R.id.button_stock_adjust);
        }
    }
}