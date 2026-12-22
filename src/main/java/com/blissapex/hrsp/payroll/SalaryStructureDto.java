package com.blissapex.hrsp.payroll;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SalaryStructureDto {
    private Long id;
    private Long employeeId;
    private String employeeCode;
    private String employeeName;
    private String departmentName;
    private String designationTitle;
    private BigDecimal basicSalary;
    private BigDecimal hra;
    private BigDecimal transportAllowance;
    private BigDecimal medicalAllowance;
    private BigDecimal specialAllowance;
    private BigDecimal providentFund;
    private BigDecimal professionalTax;
    private BigDecimal taxDeduction;
    private BigDecimal otherDeductions;
    private BigDecimal grossSalary;
    private BigDecimal netSalary;
    private LocalDate effectiveFrom;
    private boolean active;

    public static SalaryStructureDto from(SalaryStructure s) {
        return SalaryStructureDto.builder()
                .id(s.getId())
                .employeeId(s.getEmployee().getId())
                .employeeCode(s.getEmployee().getEmployeeCode())
                .employeeName(s.getEmployee().getFullName())
                .departmentName(s.getEmployee().getDepartment() != null ? s.getEmployee().getDepartment().getName() : null)
                .designationTitle(s.getEmployee().getDesignation() != null ? s.getEmployee().getDesignation().getTitle() : null)
                .basicSalary(s.getBasicSalary())
                .hra(s.getHra())
                .transportAllowance(s.getTransportAllowance())
                .medicalAllowance(s.getMedicalAllowance())
                .specialAllowance(s.getSpecialAllowance())
                .providentFund(s.getProvidentFund())
                .professionalTax(s.getProfessionalTax())
                .taxDeduction(s.getTaxDeduction())
                .otherDeductions(s.getOtherDeductions())
                .grossSalary(s.getGrossSalary())
                .netSalary(s.getNetSalary())
                .effectiveFrom(s.getEffectiveFrom())
                .active(s.isActive())
                .build();
    }

    @Data
    public static class Request {
        @NotNull(message = "Employee ID is required")
        private Long employeeId;

        @NotNull(message = "Basic salary is required")
        @DecimalMin("0.00")
        private BigDecimal basicSalary;

        @DecimalMin("0.00")
        private BigDecimal hra = BigDecimal.ZERO;

        @DecimalMin("0.00")
        private BigDecimal transportAllowance = BigDecimal.ZERO;

        @DecimalMin("0.00")
        private BigDecimal medicalAllowance = BigDecimal.ZERO;

        @DecimalMin("0.00")
        private BigDecimal specialAllowance = BigDecimal.ZERO;

        @DecimalMin("0.00")
        private BigDecimal providentFund = BigDecimal.ZERO;

        @DecimalMin("0.00")
        private BigDecimal professionalTax = BigDecimal.ZERO;

        @DecimalMin("0.00")
        private BigDecimal taxDeduction = BigDecimal.ZERO;

        @DecimalMin("0.00")
        private BigDecimal otherDeductions = BigDecimal.ZERO;

        @NotNull(message = "Effective from date is required")
        private LocalDate effectiveFrom;

        private boolean active = true;
    }
}
