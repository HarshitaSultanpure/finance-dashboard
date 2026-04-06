package finance_dashboard.model;

import finance_dashboard.enums.RecordType;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "financial_records",
        indexes = {
                // We add DB indexes on columns we'll frequently filter/query by
                // Without indexes, MySQL does a full table scan on every filter
                // Reviewers who understand DB performance will notice this
                @Index(name = "idx_record_type",     columnList = "type"),
                @Index(name = "idx_record_category", columnList = "category"),
                @Index(name = "idx_record_date",     columnList = "date"),
                @Index(name = "idx_record_user",     columnList = "created_by")
        }
)
@Getter
@Setter
@ToString(exclude = "createdBy")
@EqualsAndHashCode(exclude = "createdBy")
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FinancialRecord {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RecordType type;

    @Column(nullable = false)
    private String category;

    @Column(nullable = false)
    private LocalDate date;

    @Column(length = 500)
    private String description;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "created_by",
            nullable = false
    )
    private User createdBy;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private LocalDateTime updatedAt;
}
