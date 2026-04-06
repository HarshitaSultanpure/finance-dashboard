package finance_dashboard.dto.response;

import lombok.*;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DashboardSummaryResponse {
    private BigDecimal totalIncome;
    private BigDecimal totalExpenses;
    private BigDecimal netBalance;

    private Map<String, BigDecimal> categoryTotals;
    private Map<String, BigDecimal> monthlyIncome;
    private Map<String, BigDecimal> monthlyExpenses;

    private List<FinancialRecordResponse> recentRecords;

    private Long totalRecords;
    private Long incomeCount;
    private Long expenseCount;
}
