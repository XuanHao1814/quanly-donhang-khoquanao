package com.quanly.api.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.quanly.api.dto.OrderStatsResponse;
import com.quanly.api.dto.OverviewResponse;
import com.quanly.api.dto.RevenueResponse;

/** Chi DOC: gop thong ke don, doanh thu va ton kho, tai su dung cac service da kiem thu. */
@Service
public class ReportOverviewService {

    private final ReportService reportService;
    private final StockReportService stockReportService;

    public ReportOverviewService(ReportService reportService, StockReportService stockReportService) {
        this.reportService = reportService;
        this.stockReportService = stockReportService;
    }

    @Transactional(readOnly = true)
    public OverviewResponse overview(String from, String to) {
        OrderStatsResponse orders = reportService.orderStats(from, to);
        RevenueResponse revenue = reportService.revenue(from, to);
        StockReportService.StockCounts counts = stockReportService.counts();
        return new OverviewResponse(orders, revenue,
                counts.active(), counts.lowStock(), counts.outOfStock());
    }
}