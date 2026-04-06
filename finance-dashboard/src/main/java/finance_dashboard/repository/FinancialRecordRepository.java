package finance_dashboard.repository;

import finance_dashboard.enums.RecordType;
import finance_dashboard.model.FinancialRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Repository
public interface FinancialRecordRepository extends JpaRepository<FinancialRecord, Long> {
    List<FinancialRecord> findByType(RecordType type);
    List<FinancialRecord> findByCategory(String category);
    List<FinancialRecord> findByDateBetween(LocalDate startDate, LocalDate endDate);
    List<FinancialRecord> findByTypeAndDateBetween(
            RecordType type,
            LocalDate startDate,
            LocalDate endDate
    );

    List<FinancialRecord> findByCategoryAndType(String category, RecordType type);
    List<FinancialRecord> findByCreatedById(Long userId);

    @Query("SELECT COALESCE(SUM(f.amount), 0) FROM FinancialRecord f " +
            "WHERE f.type = 'INCOME'")
    BigDecimal getTotalIncome();

    @Query("SELECT COALESCE(SUM(f.amount), 0) FROM FinancialRecord f " +
            "WHERE f.type = 'EXPENSE'")
    BigDecimal getTotalExpenses();

    @Query("SELECT COALESCE(SUM(f.amount), 0) FROM FinancialRecord f " +
            "WHERE f.type = 'INCOME' " +
            "AND f.date BETWEEN :startDate AND :endDate")
    BigDecimal getTotalIncomeByDateRange(
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );

    @Query("SELECT COALESCE(SUM(f.amount), 0) FROM FinancialRecord f " +
            "WHERE f.type = 'EXPENSE' " +
            "AND f.date BETWEEN :startDate AND :endDate")
    BigDecimal getTotalExpensesByDateRange(
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );

    @Query("SELECT f.category, SUM(f.amount) FROM FinancialRecord f " +
            "WHERE f.type = :type " +
            "GROUP BY f.category " +
            "ORDER BY SUM(f.amount) DESC")
    List<Object[]> getCategoryTotals(@Param("type") RecordType type);

    @Query(value =
            "SELECT DATE_FORMAT(date, '%Y-%m') as month, " +
                    "SUM(amount) as total " +
                    "FROM financial_records " +
                    "WHERE type = 'INCOME' " +
                    "GROUP BY DATE_FORMAT(date, '%Y-%m') " +
                    "ORDER BY month ASC",
            nativeQuery = true)
    List<Object[]> getMonthlyIncomeTrend();

    @Query(value =
            "SELECT DATE_FORMAT(date, '%Y-%m') as month, " +
                    "SUM(amount) as total " +
                    "FROM financial_records " +
                    "WHERE type = 'EXPENSE' " +
                    "GROUP BY DATE_FORMAT(date, '%Y-%m') " +
                    "ORDER BY month ASC",
            nativeQuery = true)
    List<Object[]> getMonthlyExpenseTrend();

    @Query("SELECT f FROM FinancialRecord f " +
            "ORDER BY f.date DESC, f.createdAt DESC")
    List<FinancialRecord> findRecentRecords(
            org.springframework.data.domain.Pageable pageable
    );

    @Query("SELECT f FROM FinancialRecord f WHERE " +
            "(:type IS NULL OR f.type = :type) AND " +
            "(:category IS NULL OR LOWER(f.category) = LOWER(:category)) AND " +
            "(:startDate IS NULL OR f.date >= :startDate) AND " +
            "(:endDate IS NULL OR f.date <= :endDate)")
    List<FinancialRecord> findWithFilters(
            @Param("type") RecordType type,
            @Param("category") String category,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );
}
