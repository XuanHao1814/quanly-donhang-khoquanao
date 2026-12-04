package com.example.quanlydonhang;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;
import androidx.recyclerview.widget.RecyclerView;

import java.text.NumberFormat;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Dua danh sach don hang vao RecyclerView, loc theo trang thai va tu khoa. */
public class OrderAdapter extends RecyclerView.Adapter<OrderAdapter.ViewHolder> {

    public interface OnItemClickListener {
        void onItemClick(OrderItem item);
    }

    private static final NumberFormat MONEY =
            NumberFormat.getIntegerInstance(Locale.forLanguageTag("vi-VN"));

    private final List<OrderItem> all;
    private final List<OrderItem> shown = new ArrayList<>();
    private final OnItemClickListener listener;

    public OrderAdapter(List<OrderItem> items, OnItemClickListener listener) {
        this.all = new ArrayList<>(items);
        this.shown.addAll(items);
        this.listener = listener;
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

    /**
     * Loc theo trang thai (null = tat ca) va tu khoa (ma don hoac ten khach).
     * Tra ve so don con lai.
     */
    public int setFilter(String keyword, String status) {
        String key = normalize(keyword).trim();
        shown.clear();
        for (OrderItem item : all) {
            boolean statusOk = status == null || status.equals(item.getStatus());
            String code = "don #" + item.getId();
            boolean keyOk = key.isEmpty()
                    || code.contains(key)
                    || normalize(item.getOrderCode()).contains(key)
                    || normalize(item.getCustomerName()).contains(key);
            if (statusOk && keyOk) {
                shown.add(item);
            }
        }
        notifyDataSetChanged();
        return shown.size();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_order, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        OrderItem item = shown.get(position);
        Context context = holder.itemView.getContext();

        holder.textCode.setText(item.getOrderCode().isEmpty()
                ? context.getString(R.string.order_code, item.getId())
                : item.getOrderCode());
        holder.textCustomer.setText(item.getCustomerName());
        if (item.getItemCount() < 0) {
            holder.textMeta.setText(context.getString(R.string.order_meta_api,
                    item.getCreatedAt()));
        } else {
            holder.textMeta.setText(context.getString(R.string.order_meta,
                    item.getCreatedAt(), item.getItemCount()));
        }
        holder.textTotal.setText(context.getString(R.string.order_total,
                MONEY.format(item.getTotalAmount())));
        bindStatus(context, holder.textStatus, item.getStatus());

        holder.itemView.setOnClickListener(v -> {
            int pos = holder.getAdapterPosition();
            if (pos != RecyclerView.NO_POSITION) {
                listener.onItemClick(shown.get(pos));
            }
        });
    }

    /** Dat chu va mau cho nhan trang thai. */
    static void bindStatus(Context context, TextView view, String status) {
        int labelRes;
        int bgColorRes;
        int textColorRes;
        if (OrderItem.CONFIRMED.equals(status)) {
            labelRes = R.string.order_status_confirmed;
            bgColorRes = R.color.order_confirmed_bg;
            textColorRes = R.color.order_confirmed_text;
        } else if (OrderItem.SHIPPING.equals(status)) {
            labelRes = R.string.order_status_shipping;
            bgColorRes = R.color.order_shipping_bg;
            textColorRes = R.color.order_shipping_text;
        } else if (OrderItem.COMPLETED.equals(status)) {
            labelRes = R.string.order_status_completed;
            bgColorRes = R.color.order_completed_bg;
            textColorRes = R.color.order_completed_text;
        } else if (OrderItem.CANCELLED.equals(status)) {
            labelRes = R.string.order_status_cancelled;
            bgColorRes = R.color.order_cancelled_bg;
            textColorRes = R.color.order_cancelled_text;
        } else {
            labelRes = R.string.order_status_draft;
            bgColorRes = R.color.order_draft_bg;
            textColorRes = R.color.order_draft_text;
        }
        view.setText(labelRes);
        view.setTextColor(ContextCompat.getColor(context, textColorRes));
        ViewCompat.setBackgroundTintList(view,
                ColorStateList.valueOf(ContextCompat.getColor(context, bgColorRes)));
    }

    @Override
    public int getItemCount() {
        return shown.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView textCode;
        final TextView textStatus;
        final TextView textCustomer;
        final TextView textMeta;
        final TextView textTotal;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            textCode = itemView.findViewById(R.id.text_order_code);
            textStatus = itemView.findViewById(R.id.text_order_status);
            textCustomer = itemView.findViewById(R.id.text_order_customer);
            textMeta = itemView.findViewById(R.id.text_order_meta);
            textTotal = itemView.findViewById(R.id.text_order_total);
        }
    }
}