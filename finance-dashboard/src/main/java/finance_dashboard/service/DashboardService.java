package finance_dashboard.service;

import finance_dashboard.dto.response.DashboardSummaryResponse;
import finance_dashboard.dto.response.FinancialRecordResponse;
import finance_dashboard.enums.RecordType;
import finance_dashboard.exception.AccessDeniedException;
import finance_dashboard.repository.FinancialRecordRepository;
import finance_dashboard.security.UserContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

    @Service
    @RequiredArgsConstructor
    @Slf4j
    public class DashboardService {

        private final FinancialRecordRepository recordRepository;
        private final FinancialRecordService recordService;

        @Transactional(readOnly = true)
        public DashboardSummaryResponse getFullSummary() {
            BigDecimal totalIncome = recordRepository.getTotalIncome();
            BigDecimal totalExpenses = recordRepository.getTotalExpenses();
            BigDecimal netBalance = totalIncome.subtract(totalExpenses);

            long totalRecords = recordRepository.count();

            long incomeCount = recordRepository
                    .findByType(RecordType.INCOME).size();

            long expenseCount = recordRepository
                    .findByType(RecordType.EXPENSE).size();

            Map<String, BigDecimal> categoryTotals =
                    buildCategoryTotals(RecordType.EXPENSE);

            List<FinancialRecordResponse> recentRecords = getRecentRecords();

            Map<String, BigDecimal> monthlyIncome = buildMonthlyTrend(
                    recordRepository.getMonthlyIncomeTrend()
            );

            Map<String, BigDecimal> monthlyExpenses = buildMonthlyTrend(
                    recordRepository.getMonthlyExpenseTrend()
            );

            log.info("Dashboard summary generated for user: {}",
                    UserContext.getCurrentUser().getEmail());

            return DashboardSummaryResponse.builder()
                    .totalIncome(totalIncome)
                    .totalExpenses(totalExpenses)
                    .netBalance(netBalance)
                    .categoryTotals(categoryTotals)
                    .monthlyIncome(monthlyIncome)
                    .monthlyExpenses(monthlyExpenses)
                    .recentRecords(recentRecords)
                    .totalRecords(totalRecords)
                    .incomeCount(incomeCount)
                    .expenseCount(expenseCount)
                    .build();
        }

        @Transactional(readOnly = true)
        public Map<String, BigDecimal> getCategoryTotals(RecordType type) {

            // Only ANALYST and ADMIN can access detailed breakdowns
            if (!UserContext.canViewAnalytics()) {
                throw new AccessDeniedException(
                        "Only ANALYST and ADMIN users can access category analytics"
                );
            }

            RecordType queryType = (type != null) ? type : RecordType.EXPENSE;

            return buildCategoryTotals(queryType);
        }

        @Transactional(readOnly = true)
        public Map<String, Object> getMonthlyTrends() {

            if (!UserContext.canViewAnalytics()) {
                throw new AccessDeniedException(
                        "Only ANALYST and ADMIN users can access trend analytics"
                );
            }

            Map<String, BigDecimal> incomeTrend = buildMonthlyTrend(
                    recordRepository.getMonthlyIncomeTrend()
            );

            Map<String, BigDecimal> expenseTrend = buildMonthlyTrend(
                    recordRepository.getMonthlyExpenseTrend()
            );

            Map<String, BigDecimal> netTrend = new LinkedHashMap<>();

            incomeTrend.keySet().forEach(month -> {
                BigDecimal income = incomeTrend.getOrDefault(
                        month, BigDecimal.ZERO);
                BigDecimal expense = expenseTrend.getOrDefault(
                        month, BigDecimal.ZERO);
                netTrend.put(month, income.subtract(expense));
            });

            expenseTrend.keySet().forEach(month -> {
                if (!netTrend.containsKey(month)) {
                    netTrend.put(month,
                            BigDecimal.ZERO.subtract(
                                    expenseTrend.get(month)
                            ));
                }
            });

            Map<String, Object> result = new LinkedHashMap<>();
            result.put("monthlyIncome", incomeTrend);
            result.put("monthlyExpenses", expenseTrend);
            result.put("netMonthly", netTrend);

            return result;
        }

        @Transactional(readOnly = true)
        public List<FinancialRecordResponse> getRecentRecords() {

            return recordRepository
                    .findRecentRecords(PageRequest.of(0, 5))
                    .stream()
                    .map(recordService::mapToResponse)
                    .collect(Collectors.toList());
        }
        private Map<String, BigDecimal> buildCategoryTotals(RecordType type) {
            List<Object[]> rawResults = recordRepository.getCategoryTotals(type);

            Map<String, BigDecimal> categoryTotals = new LinkedHashMap<>();

            for (Object[] row : rawResults) {
                String category = (String) row[0];
                BigDecimal total = (BigDecimal) row[1];
                categoryTotals.put(category, total);
            }

            return categoryTotals;
        }

        private Map<String, BigDecimal> buildMonthlyTrend(List<Object[]> rawResults) {
            Map<String, BigDecimal> trend = new LinkedHashMap<>();

            for (Object[] row : rawResults) {
                String month = (String) row[0];
                BigDecimal total = (BigDecimal) row[1];
                trend.put(month, total);
            }

            return trend;
        }
    }
