package com.blissapex.hrsp.payroll;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PayrollDto {
    private Long id;
    private Long employeeId;
    private String employeeCode;
    private String employeeName;
    private String departmentName;
    private Integer year;
    private Integer month;
    private Integer workingDays;
    private Integer presentDays;
    private Integer leaveDays;
    private Integer unpaidLeaveDays;
    private BigDecimal basicSalary;
    private BigDecimal totalAllowances;
    private BigDecimal bonus;
    private BigDecimal unpaidLeaveDeduction;
    private BigDecimal totalDeductions;
    private BigDecimal grossSalary;
    private BigDecimal netSalary;
    private PayrollStatus status;
    private String processedBy;
    private LocalDateTime processedAt;
    private LocalDateTime paidAt;
    private String notes;
    private Long payslipId;

    public static PayrollDto from(Payroll p, Long payslipId) {
        return PayrollDto.builder()
                .id(p.getId())
                .employeeId(p.getEmployee().getId())
                .employeeCode(p.getEmployee().getEmployeeCode())
                .employeeName(p.getEmployee().getFullName())
                .departmentName(p.getEmployee().getDepartment() != null ? p.getEmployee().getDepartment().getName() : null)
                .year(p.getYear())
                .month(p.getMonth())
                .workingDays(p.getWorkingDays())
                .presentDays(p.getPresentDays())
                .leaveDays(p.getLeaveDays())
                .unpaidLeaveDays(p.getUnpaidLeaveDays())
                .basicSalary(p.getBasicSalary())
                .totalAllowances(p.getTotalAllowances())
                .bonus(p.getBonus())
                .unpaidLeaveDeduction(p.getUnpaidLeaveDeduction())
                .totalDeductions(p.getTotalDeductions())
                .grossSalary(p.getGrossSalary())
                .netSalary(p.getNetSalary())
                .status(p.getStatus())
                .processedBy(p.getProcessedBy())
                .processedAt(p.getProcessedAt())
                .paidAt(p.getPaidAt())
                .notes(p.getNotes())
                .payslipId(payslipId)
                .build();
    }

    @Data
    public static class GenerateRequest {
        private Long employeeId;

        @NotNull(message = "Year is required")
        @Min(2020)
        @Max(2100)
        private Integer year;

        @NotNull(message = "Month is required")
        @Min(1)
        @Max(12)
        private Integer month;

        @DecimalMin("0.00")
        private BigDecimal bonus = BigDecimal.ZERO;

        private String notes;
    }
}
