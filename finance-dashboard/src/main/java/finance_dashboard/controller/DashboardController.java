package finance_dashboard.controller;

import finance_dashboard.dto.response.ApiResponse;
import finance_dashboard.dto.response.DashboardSummaryResponse;
import finance_dashboard.dto.response.FinancialRecordResponse;
import finance_dashboard.enums.RecordType;
import finance_dashboard.service.DashboardService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
@Slf4j
public class DashboardController {

    private final DashboardService dashboardService;

    @GetMapping("/summary")
    public ResponseEntity<ApiResponse<DashboardSummaryResponse>> getFullSummary() {

        DashboardSummaryResponse summary = dashboardService.getFullSummary();

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Dashboard summary retrieved successfully", summary
                )
        );
    }

    @GetMapping("/category-totals")
    public ResponseEntity<ApiResponse<Map<String, BigDecimal>>> getCategoryTotals(
            @RequestParam(required = false) RecordType type) {

        Map<String, BigDecimal> totals = dashboardService.getCategoryTotals(type);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Category totals retrieved successfully", totals
                )
        );
    }

    @GetMapping("/trends")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getMonthlyTrends() {

        Map<String, Object> trends = dashboardService.getMonthlyTrends();

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Monthly trends retrieved successfully", trends
                )
        );
    }

    @GetMapping("/recent")
    public ResponseEntity<ApiResponse<List<FinancialRecordResponse>>> getRecentRecords() {

        List<FinancialRecordResponse> recent = dashboardService.getRecentRecords();

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Recent records retrieved successfully", recent
                )
        );
    }
}
