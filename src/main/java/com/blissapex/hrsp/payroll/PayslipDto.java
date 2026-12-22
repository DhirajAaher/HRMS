package com.blissapex.hrsp.payroll;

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
public class PayslipDto {
    private Long id;
    private Long payrollId;
    private String payslipNumber;
    private Long employeeId;
    private String employeeCode;
    private String employeeName;
    private String departmentName;
    private String designationTitle;
    private Integer year;
    private Integer month;
    private LocalDateTime generatedAt;
    private BigDecimal basicSalary;
    private BigDecimal hra;
    private BigDecimal transportAllowance;
    private BigDecimal medicalAllowance;
    private BigDecimal specialAllowance;
    private BigDecimal bonus;
    private BigDecimal grossSalary;
    private BigDecimal providentFund;
    private BigDecimal professionalTax;
    private BigDecimal taxDeduction;
    private BigDecimal otherDeductions;
    private BigDecimal unpaidLeaveDeduction;
    private BigDecimal totalDeductions;
    private BigDecimal netSalary;

    public static PayslipDto from(Payslip ps) {
        return PayslipDto.builder()
                .id(ps.getId())
                .payrollId(ps.getPayroll().getId())
                .payslipNumber(ps.getPayslipNumber())
                .employeeId(ps.getEmployee().getId())
                .employeeCode(ps.getEmployee().getEmployeeCode())
                .employeeName(ps.getEmployee().getFullName())
                .departmentName(ps.getEmployee().getDepartment() != null ? ps.getEmployee().getDepartment().getName() : null)
                .designationTitle(ps.getEmployee().getDesignation() != null ? ps.getEmployee().getDesignation().getTitle() : null)
                .year(ps.getYear())
                .month(ps.getMonth())
                .generatedAt(ps.getGeneratedAt())
                .basicSalary(ps.getBasicSalary())
                .hra(ps.getHra())
                .transportAllowance(ps.getTransportAllowance())
                .medicalAllowance(ps.getMedicalAllowance())
                .specialAllowance(ps.getSpecialAllowance())
                .bonus(ps.getBonus())
                .grossSalary(ps.getGrossSalary())
                .providentFund(ps.getProvidentFund())
                .professionalTax(ps.getProfessionalTax())
                .taxDeduction(ps.getTaxDeduction())
                .otherDeductions(ps.getOtherDeductions())
                .unpaidLeaveDeduction(ps.getUnpaidLeaveDeduction())
                .totalDeductions(ps.getTotalDeductions())
                .netSalary(ps.getNetSalary())
                .build();
    }
}
