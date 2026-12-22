package com.blissapex.hrsp.performance;

import com.blissapex.hrsp.common.BaseEntity;
import com.blissapex.hrsp.employee.Employee;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "performance_reviews", indexes = {
        @Index(name = "idx_perf_employee", columnList = "employee_id"),
        @Index(name = "idx_perf_period", columnList = "review_period"),
        @Index(name = "idx_perf_status", columnList = "status")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PerformanceReview extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "employee_id", nullable = false)
    private Employee employee;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reviewer_id")
    private Employee reviewer;

    @Column(name = "review_period", nullable = false, length = 60)
    private String reviewPeriod;

    @Column(nullable = false, length = 1500)
    private String goals;

    @Column(length = 1500)
    private String achievements;

    @Column(length = 1500)
    private String feedback;

    @Column(nullable = false, precision = 3, scale = 1)
    private BigDecimal rating;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 25)
    @Builder.Default
    private ReviewStatus status = ReviewStatus.SUBMITTED;

    @Column(name = "reviewed_at")
    private LocalDateTime reviewedAt;

    @Column(name = "employee_comments", length = 1000)
    private String employeeComments;
}
