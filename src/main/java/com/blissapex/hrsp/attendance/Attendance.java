package com.blissapex.hrsp.attendance;

import com.blissapex.hrsp.common.BaseEntity;
import com.blissapex.hrsp.employee.Employee;
import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

@Entity
@Table(name = "attendance", indexes = {
                @Index(name = "idx_attendance_date", columnList = "attendance_date"),
                @Index(name = "idx_attendance_status", columnList = "status")
}, uniqueConstraints = {
                @UniqueConstraint(name = "uk_attendance_employee_date", columnNames = { "employee_id",
                                "attendance_date" })
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Attendance extends BaseEntity {

        @Id
        @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;

        @ManyToOne(fetch = FetchType.LAZY)
        @JoinColumn(name = "employee_id", nullable = false)
        private Employee employee;

        @Column(name = "attendance_date", nullable = false)
        private LocalDate attendanceDate;

        @Column(name = "check_in_time")
        private LocalTime checkInTime;

        @Column(name = "check_out_time")
        private LocalTime checkOutTime;

        @Column(name = "working_hours", precision = 5, scale = 2)
        private BigDecimal workingHours;

        @Column(nullable = false)
        @Builder.Default
        private boolean late = false;

        @Column(name = "late_minutes")
        private Integer lateMinutes;

        @Enumerated(EnumType.STRING)
        @Column(nullable = false, length = 25)
        private AttendanceStatus status;

        @Column(length = 300)
        private String remarks;
}
