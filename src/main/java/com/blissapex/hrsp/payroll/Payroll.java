package com.blissapex.hrsp.payroll;

import com.blissapex.hrsp.common.BaseEntity;
import com.blissapex.hrsp.employee.Employee;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "payroll", indexes = {
        @Index(name = "idx_payroll_period", columnList = "payroll_year, payroll_month"),
        @Index(name = "idx_payroll_status", columnList = "status")
}, uniqueConstraints = {
        @UniqueConstraint(name = "uk_payroll_employee_period",
                columnNames = {"employee_id", "payroll_year", "payroll_month"})
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Payroll extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "employee_id", nullable = false)
    private Employee employee;

    @Column(name = "payroll_year", nullable = false)
    private Integer year;

    @Column(name = "payroll_month", nullable = false)
    private Integer month;

    @Column(name = "working_days", nullable = false)
    private Integer workingDays;

    @Column(name = "present_days", nullable = false)
    private Integer presentDays;

    @Column(name = "leave_days", nullable = false)
    private Integer leaveDays;

    @Column(name = "unpaid_leave_days", nullable = false)
    private Integer unpaidLeaveDays;

    @Column(name = "basic_salary", nullable = false, precision = 12, scale = 2)
    private BigDecimal basicSalary;

    @Column(name = "total_allowances", nullable = false, precision = 12, scale = 2)
    private BigDecimal totalAllowances;

    @Column(nullable = false, precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal bonus = BigDecimal.ZERO;

    @Column(name = "unpaid_leave_deduction", nullable = false, precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal unpaidLeaveDeduction = BigDecimal.ZERO;

    @Column(name = "total_deductions", nullable = false, precision = 12, scale = 2)
    private BigDecimal totalDeductions;

    @Column(name = "gross_salary", nullable = false, precision = 12, scale = 2)
    private BigDecimal grossSalary;

    @Column(name = "net_salary", nullable = false, precision = 12, scale = 2)
    private BigDecimal netSalary;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 25)
    @Builder.Default
    private PayrollStatus status = PayrollStatus.DRAFT;

    @Column(name = "processed_by", length = 120)
    private String processedBy;

    @Column(name = "processed_at")
    private LocalDateTime processedAt;

    @Column(name = "paid_at")
    private LocalDateTime paidAt;

    @Column(length = 400)
    private String notes;
}
