package com.blissapex.hrsp.leave;

import com.blissapex.hrsp.common.BaseEntity;
import com.blissapex.hrsp.employee.Employee;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "leave_balances", indexes = {
        @Index(name = "idx_leave_balances_employee_year", columnList = "employee_id, leave_year")
}, uniqueConstraints = {
        @UniqueConstraint(name = "uk_leave_balance_emp_type_year",
                columnNames = {"employee_id", "leave_type_id", "leave_year"})
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LeaveBalance extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "employee_id", nullable = false)
    private Employee employee;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "leave_type_id", nullable = false)
    private LeaveType leaveType;

    @Column(name = "leave_year", nullable = false)
    private Integer year;

    @Column(name = "allocated_days", nullable = false)
    private Integer allocatedDays;

    @Column(name = "used_days", nullable = false)
    @Builder.Default
    private Integer usedDays = 0;

    @Column(name = "remaining_days", nullable = false)
    private Integer remainingDays;

    @Version
    private Long version;
}
