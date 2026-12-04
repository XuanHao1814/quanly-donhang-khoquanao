package com.example.quanlydonhang;

import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.util.Pair;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.quanlydonhang.api.ApiCallback;
import com.example.quanlydonhang.api.ApiClient;
import com.example.quanlydonhang.api.LowStockReportResponse;
import com.example.quanlydonhang.api.OrderStatsResponse;
import com.example.quanlydonhang.api.OverviewResponse;
import com.example.quanlydonhang.api.RevenueResponse;
import com.example.quanlydonhang.api.TopProductsResponse;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.datepicker.MaterialDatePicker;
import com.google.android.material.tabs.TabLayout;

import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

import retrofit2.Call;

public class ReportActivity extends AppCompatActivity {

    // Thu tu tab trong activity_report.xml.
    private static final int TAB_ALL = 0;
    private static final int TAB_7DAYS = 1;
    private static final int TAB_TODAY = 2;
    private static final int TAB_MONTH = 3;
    private static final int TAB_CUSTOM = 4;

    private static final int LOW_STOCK_SHOWN = 5;
    private static final String TOP_LIMIT = "5";
    private static final NumberFormat MONEY =
            NumberFormat.getIntegerInstance(Locale.forLanguageTag("vi-VN"));

    private TabLayout tabReport;
    private TextView textRevenue;
    private TextView textLowTitle;
    private TextView textRange;
    private TextView textNote;
    private LinearLayout containerRevenue;
    private LinearLayout containerStatus;
    private LinearLayout containerTop;
    private LinearLayout containerLow;

    // Khoang ngay nguoi dung chon o tab "Chon ngay": tu ngay dau den ngay cuoi (tinh tron ngay).
    private Date customFrom;
    private Date customLastDay;
    private int lastNormalTab = TAB_ALL;

    // Ba lan goi API cho moi lan tai; so lan con cho va loi dau tien (neu co).
    private Call<OverviewResponse> overviewCall;
    private Call<TopProductsResponse> topCall;
    private Call<LowStockReportResponse> lowCall;
    private int pending = 0;
    private String loadError = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_report);

        // Thanh tieu de nam duoi thanh trang thai.
        final MaterialToolbar toolbar = findViewById(R.id.toolbar);
        final int toolbarTop = toolbar.getPaddingTop();
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.report_root), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, 0, bars.right, bars.bottom);
            toolbar.setPadding(toolbar.getPaddingLeft(), toolbarTop + bars.top,
                    toolbar.getPaddingRight(), toolbar.getPaddingBottom());
            return insets;
        });
        toolbar.setNavigationOnClickListener(v -> finish());

        // Chi OWNER duoc xem thong ke (viec chan that su nam o may chu).
        boolean isOwner = "OWNER".equals(getIntent().getStringExtra("role"));
        if (!isOwner) {
            Toast.makeText(this, R.string.report_owner_only, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        tabReport = findViewById(R.id.tab_report);
        textRevenue = findViewById(R.id.text_revenue);
        textLowTitle = findViewById(R.id.text_low_title);
        textRange = findViewById(R.id.text_range);
        textNote = findViewById(R.id.text_report_note);
        containerRevenue = findViewById(R.id.container_revenue_rows);
        containerStatus = findViewById(R.id.container_status_rows);
        containerTop = findViewById(R.id.container_top);
        containerLow = findViewById(R.id.container_low);

        // Doi tab thi tai lai so lieu. Tab "Chon ngay" mo lich de chon khoang ngay.
        tabReport.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                int position = tab.getPosition();
                if (position == TAB_CUSTOM) {
                    render();
                    if (customFrom == null) {
                        openRangePicker(); // lan dau chua co khoang ngay nen mo lich ngay
                    }
                } else {
                    lastNormalTab = position;
                    render();
                }
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {
            }

            @Override
            public void onTabReselected(TabLayout.Tab tab) {
                if (tab.getPosition() == TAB_CUSTOM) {
                    openRangePicker(); // bam lai tab de doi khoang ngay
                }
            }
        });
    }

    /** Chay moi khi man hinh hien ra, de so lieu cap nhat sau khi doi don hang hoac ton kho. */
    @Override
    protected void onResume() {
        super.onResume();
        if (tabReport != null) {
            render();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        cancelCalls();
    }

    private void cancelCalls() {
        if (overviewCall != null) {
            overviewCall.cancel();
        }
        if (topCall != null) {
            topCall.cancel();
        }
        if (lowCall != null) {
            lowCall.cancel();
        }
    }

    private int selectedTab() {
        return Math.max(tabReport.getSelectedTabPosition(), 0);
    }

    private static Calendar startOfToday() {
        Calendar c = Calendar.getInstance();
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c;
    }

    /** Ngay bat dau cua khoang dang chon; null = khong gioi han. */
    private Date periodStart() {
        int position = selectedTab();
        if (position == TAB_7DAYS) {
            Calendar c = startOfToday();
            c.add(Calendar.DAY_OF_YEAR, -6); // hom nay va 6 ngay truoc
            return c.getTime();
        }
        if (position == TAB_TODAY) {
            return startOfToday().getTime();
        }
        if (position == TAB_MONTH) {
            Calendar c = startOfToday();
            c.set(Calendar.DAY_OF_MONTH, 1); // ngay dau thang hien tai
            return c.getTime();
        }
        if (position == TAB_CUSTOM) {
            return customFrom; // null neu chua chon thi tinh nhu tat ca
        }
        return null;
    }

    /** Ngay cuoi (tinh ca ngay do) cua khoang dang chon; null = khong gioi han. */
    private Date periodLastDay() {
        int position = selectedTab();
        if (position == TAB_ALL) {
            return null;
        }
        if (position == TAB_CUSTOM) {
            return customFrom == null ? null : customLastDay;
        }
        return startOfToday().getTime(); // 7 ngay, hom nay, thang nay: den het hom nay
    }

    private static String apiDate(Date date) {
        return date == null ? null : new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(date);
    }

    /** Hien dong ghi ro khoang ngay dang xem. */
    private void updateRangeLabel() {
        int position = selectedTab();
        if (position == TAB_ALL) {
            textRange.setVisibility(View.GONE);
            return;
        }

        SimpleDateFormat format = new SimpleDateFormat("dd/MM/yyyy",
                Locale.forLanguageTag("vi-VN"));
        Date today = startOfToday().getTime();
        Date from;
        Date to;
        if (position == TAB_TODAY) {
            from = today;
            to = today;
        } else if (position == TAB_CUSTOM) {
            if (customFrom == null) {
                textRange.setText(R.string.report_range_hint);
                textRange.setVisibility(View.VISIBLE);
                return;
            }
            from = customFrom;
            to = customLastDay;
        } else {
            from = periodStart();
            to = today;
        }
        textRange.setText(getString(R.string.report_range_label,
                format.format(from), format.format(to)));
        textRange.setVisibility(View.VISIBLE);
    }

    /** Doi moc ngay ma lich tra ve (nua dem gio UTC) thanh 0 gio cua ngay do theo gio may. */
    private static Calendar localDayFromUtc(long utcMillis) {
        Calendar utc = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
        utc.setTimeInMillis(utcMillis);
        Calendar local = Calendar.getInstance();
        local.clear();
        local.set(utc.get(Calendar.YEAR), utc.get(Calendar.MONTH),
                utc.get(Calendar.DAY_OF_MONTH), 0, 0, 0);
        return local;
    }

    /** Mo lich chon khoang ngay tu A den B (lich tu dam bao ngay dau khong sau ngay cuoi). */
    private void openRangePicker() {
        MaterialDatePicker<Pair<Long, Long>> picker = MaterialDatePicker.Builder
                .dateRangePicker()
                .setTitleText(R.string.report_range_title)
                .build();

        picker.addOnPositiveButtonClickListener(selection -> {
            customFrom = localDayFromUtc(selection.first).getTime();
            customLastDay = localDayFromUtc(selection.second).getTime();
            render();
        });
        picker.addOnNegativeButtonClickListener(v -> cancelRangePicker());
        picker.addOnCancelListener(dialog -> cancelRangePicker());
        picker.show(getSupportFragmentManager(), "report_range");
    }

    /** Huy lich: neu chua tung chon khoang ngay thi quay ve tab truoc do. */
    private void cancelRangePicker() {
        if (customFrom == null) {
            TabLayout.Tab tab = tabReport.getTabAt(lastNormalTab);
            if (tab != null) {
                tab.select();
            }
        }
    }

    // ---------------------------------------------------------------- TAI DU LIEU

    /** Xoa trang cac phan truoc khi tai, de khong hien so cu cua khoang ngay khac. */
    private void clearViews() {
        textRevenue.setText(R.string.report_loading_value);
        textLowTitle.setText(R.string.report_section_low_plain);
        containerRevenue.removeAllViews();
        containerStatus.removeAllViews();
        containerTop.removeAllViews();
        containerLow.removeAllViews();
    }

    private void render() {
        updateRangeLabel();
        cancelCalls();
        clearViews();

        final String from = apiDate(periodStart());
        final String to = apiDate(periodLastDay());

        pending = 3;
        loadError = null;
        textNote.setText(R.string.report_note_loading);

        // Lan 1: doanh thu va don theo trang thai (cung mot lenh overview).
        overviewCall = ApiClient.getService().reportOverview(from, to);
        overviewCall.enqueue(new ApiCallback<OverviewResponse>() {
            @Override
            public void onSuccess(OverviewResponse body) {
                applyOverview(body);
                finishLoad(null);
            }

            @Override
            public void onError(int httpCode, String message) {
                finishLoad(message);
            }
        });

        // Lan 2: san pham ban chay trong khoang ngay.
        topCall = ApiClient.getService().reportTopProducts(from, to, TOP_LIMIT);
        topCall.enqueue(new ApiCallback<TopProductsResponse>() {
            @Override
            public void onSuccess(TopProductsResponse body) {
                applyTop(body);
                finishLoad(null);
            }

            @Override
            public void onError(int httpCode, String message) {
                finishLoad(message);
            }
        });

        // Lan 3: ton kho thap (hien tai, khong theo khoang ngay).
        lowCall = ApiClient.getService().reportLowStock(null);
        lowCall.enqueue(new ApiCallback<LowStockReportResponse>() {
            @Override
            public void onSuccess(LowStockReportResponse body) {
                applyLow(body);
                finishLoad(null);
            }

            @Override
            public void onError(int httpCode, String message) {
                finishLoad(message);
            }
        });
    }

    /** Goi sau moi lan tai xong; khi ca ba xong thi ghi dong chu thich cuoi trang. */
    private void finishLoad(String error) {
        pending--;
        if (error != null && loadError == null) {
            loadError = error;
        }
        if (pending > 0) {
            return;
        }
        if (loadError != null) {
            textNote.setText(getString(R.string.report_note_error, loadError));
        } else {
            String time = new SimpleDateFormat("HH:mm", Locale.US).format(new Date());
            textNote.setText(getString(R.string.report_note_updated, time));
        }
    }

    private String money(long value) {
        return getString(R.string.report_money, MONEY.format(value));
    }

    private int statusLabel(String status) {
        if ("DRAFT".equals(status)) {
            return R.string.order_status_draft;
        }
        if ("CONFIRMED".equals(status)) {
            return R.string.order_status_confirmed;
        }
        if ("SHIPPING".equals(status)) {
            return R.string.order_status_shipping;
        }
        if ("COMPLETED".equals(status)) {
            return R.string.order_status_completed;
        }
        if ("CANCELLED".equals(status)) {
            return R.string.order_status_cancelled;
        }
        return 0;
    }

    /** Doanh thu va don theo trang thai. */
    private void applyOverview(OverviewResponse body) {
        RevenueResponse revenue = body == null ? null : body.getRevenue();
        OrderStatsResponse orders = body == null ? null : body.getOrders();

        containerRevenue.removeAllViews();
        containerStatus.removeAllViews();

        if (revenue != null) {
            textRevenue.setText(getString(R.string.report_revenue_value,
                    MONEY.format(revenue.getRevenue())));
            addRow(containerRevenue, getString(R.string.report_row_completed),
                    String.valueOf(revenue.getCompletedOrders()));

            String avgText = revenue.getCompletedOrders() == 0
                    ? getString(R.string.report_none)
                    : money(revenue.getAverageOrderValue());
            addRow(containerRevenue, getString(R.string.report_row_avg), avgText);

            Long profit = revenue.getEstimatedGrossProfit();
            String profitText = profit == null
                    ? getString(R.string.report_profit_unknown)
                    : money(profit);
            addRow(containerRevenue, getString(R.string.report_row_profit), profitText);
        }

        if (orders != null) {
            if (orders.getByStatus() != null) {
                for (OrderStatsResponse.StatusLine line : orders.getByStatus()) {
                    int label = statusLabel(line.getStatus());
                    String name = label == 0 ? line.getStatus() : getString(label);
                    addRow(containerStatus, name, String.valueOf(line.getOrderCount()));
                }
            }
            addRow(containerStatus, getString(R.string.report_row_total_orders),
                    String.valueOf(orders.getTotalOrders()));
        }
    }

    /** San pham ban chay (theo bien the, xep theo so luong). */
    private void applyTop(TopProductsResponse body) {
        containerTop.removeAllViews();
        List<TopProductsResponse.VariantLine> lines = body == null ? null : body.getVariants();
        if (lines == null || lines.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText(R.string.report_top_empty);
            empty.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));
            empty.setTextSize(14);
            empty.setPadding(0, 12, 0, 12);
            containerTop.addView(empty);
            return;
        }
        int rank = 1;
        for (TopProductsResponse.VariantLine line : lines) {
            View view = getLayoutInflater().inflate(R.layout.item_report_top,
                    containerTop, false);
            ((TextView) view.findViewById(R.id.text_top_rank)).setText(String.valueOf(rank));
            ((TextView) view.findViewById(R.id.text_top_name)).setText(line.getProductName());
            ((TextView) view.findViewById(R.id.text_top_sku)).setText(line.getSku() + " · "
                    + getString(R.string.variant_color_size, line.getColor(), line.getSize()));
            ((TextView) view.findViewById(R.id.text_top_qty)).setText(
                    getString(R.string.report_top_qty, (int) line.getQuantitySold()));
            ((TextView) view.findViewById(R.id.text_top_revenue)).setText(
                    money(line.getSalesAmount()));
            containerTop.addView(view);
            rank++;
        }
    }

    /** Bien the sap het hang (toi da LOW_STOCK_SHOWN dong). */
    private void applyLow(LowStockReportResponse body) {
        containerLow.removeAllViews();
        long total = body == null ? 0 : body.getTotalLowStock();
        textLowTitle.setText(getString(R.string.report_section_low, (int) total));

        List<LowStockReportResponse.Item> items = body == null ? null : body.getItems();
        if (items == null || items.isEmpty()) {
            addRow(containerLow, getString(R.string.report_low_empty), "");
            return;
        }
        int shown = 0;
        for (LowStockReportResponse.Item item : items) {
            if (shown >= LOW_STOCK_SHOWN) {
                break;
            }
            String valueText = item.isOutOfStock() || item.getStockQuantity() <= 0
                    ? getString(R.string.product_out_of_stock)
                    : getString(R.string.report_low_stock, item.getStockQuantity());
            TextView value = addRow(containerLow,
                    item.getSku() + " · " + item.getProductName(), valueText);
            value.setTextColor(ContextCompat.getColor(this, R.color.danger));
            shown++;
        }
        if (total > shown) {
            addRow(containerLow, getString(R.string.report_more, (int) (total - shown)), "");
        }
    }

    /** Them mot dong nhan - gia tri vao khung; tra ve o gia tri de co the doi mau. */
    private TextView addRow(LinearLayout container, String label, String value) {
        View view = getLayoutInflater().inflate(R.layout.item_report_row, container, false);
        ((TextView) view.findViewById(R.id.text_row_label)).setText(label);
        TextView textValue = view.findViewById(R.id.text_row_value);
        textValue.setText(value);
        container.addView(view);
        return textValue;
    }
}