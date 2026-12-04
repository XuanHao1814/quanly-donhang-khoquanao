package com.example.quanlydonhang;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Dua danh sach khach hang vao RecyclerView va loc theo tu khoa. */
public class CustomerAdapter extends RecyclerView.Adapter<CustomerAdapter.ViewHolder> {

    public interface OnItemClickListener {
        void onItemClick(CustomerItem item);
    }

    private final List<CustomerItem> all;
    private final List<CustomerItem> shown = new ArrayList<>();
    private final OnItemClickListener listener;

    public CustomerAdapter(List<CustomerItem> items, OnItemClickListener listener) {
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

    /** Loc theo ten, so dien thoai, dia chi. Tra ve so khach hang con lai. */
    public int setFilter(String keyword) {
        String key = normalize(keyword).trim();
        shown.clear();
        for (CustomerItem item : all) {
            boolean match = key.isEmpty()
                    || normalize(item.getName()).contains(key)
                    || normalize(item.getPhone()).contains(key);
            if (match) {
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
                .inflate(R.layout.item_customer, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        CustomerItem item = shown.get(position);

        holder.textName.setText(item.getName());
        holder.textPhone.setText(item.getPhone());
        holder.textAddress.setText(item.getAddress().isEmpty()
                ? holder.itemView.getContext().getString(R.string.cform_no_address)
                : item.getAddress());

        // Chu cai dau cua ten goi (tu cuoi cung trong ho ten).
        String name = item.getName().trim();
        String given = name.substring(name.lastIndexOf(' ') + 1);
        holder.textInitial.setText(given.isEmpty() ? "?" : given.substring(0, 1).toUpperCase());

        holder.textOrders.setVisibility(View.GONE); // API khach hang khong co so don

        holder.itemView.setOnClickListener(v -> {
            int pos = holder.getAdapterPosition();
            if (pos != RecyclerView.NO_POSITION) {
                listener.onItemClick(shown.get(pos));
            }
        });
    }

    @Override
    public int getItemCount() {
        return shown.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView textInitial;
        final TextView textName;
        final TextView textPhone;
        final TextView textAddress;
        final TextView textOrders;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            textInitial = itemView.findViewById(R.id.text_initial);
            textName = itemView.findViewById(R.id.text_name);
            textPhone = itemView.findViewById(R.id.text_phone);
            textAddress = itemView.findViewById(R.id.text_address);
            textOrders = itemView.findViewById(R.id.text_orders);
        }
    }
}