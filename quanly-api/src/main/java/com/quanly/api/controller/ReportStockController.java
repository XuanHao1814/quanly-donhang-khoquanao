    package com.quanly.api.controller;

    import org.springframework.security.access.prepost.PreAuthorize;
    import org.springframework.web.bind.annotation.GetMapping;
    import org.springframework.web.bind.annotation.RequestMapping;
    import org.springframework.web.bind.annotation.RequestParam;
    import org.springframework.web.bind.annotation.RestController;

    import com.quanly.api.dto.LowStockReportResponse;
    import com.quanly.api.dto.OverviewResponse;
    import com.quanly.api.service.ReportOverviewService;
    import com.quanly.api.service.StockReportService;

    @RestController
    @RequestMapping("/api/reports")
    @PreAuthorize("hasRole('OWNER')")
    public class ReportStockController {

        private final StockReportService stockReportService;
        private final ReportOverviewService overviewService;

        public ReportStockController(StockReportService stockReportService,
                                     ReportOverviewService overviewService) {
            this.stockReportService = stockReportService;
            this.overviewService = overviewService;
        }

        @GetMapping("/low-stock")
        public LowStockReportResponse lowStock(@RequestParam(required = false) String limit) {
            return stockReportService.lowStock(limit);
        }

        @GetMapping("/overview")
        public OverviewResponse overview(@RequestParam(required = false) String from,
                                         @RequestParam(required = false) String to) {
            return overviewService.overview(from, to);
        }
    }