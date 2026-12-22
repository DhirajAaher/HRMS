package com.blissapex.hrsp.payroll;

import com.blissapex.hrsp.common.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/payroll")
@RequiredArgsConstructor
public class PayrollController {

    private final PayrollService payrollService;

    // --- Salary Structures ---

    @GetMapping("/salary-structures")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public ResponseEntity<ApiResponse<List<SalaryStructureDto>>> getAllSalaryStructures() {
        return ResponseEntity.ok(ApiResponse.ok(payrollService.getAllSalaryStructures()));
    }

    @GetMapping("/salary-structures/me")
    public ResponseEntity<ApiResponse<SalaryStructureDto>> getMySalaryStructure() {
        return ResponseEntity.ok(ApiResponse.ok(payrollService.getMySalaryStructure()));
    }

    @GetMapping("/salary-structures/employee/{employeeId}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public ResponseEntity<ApiResponse<SalaryStructureDto>> getEmployeeSalaryStructure(@PathVariable Long employeeId) {
        return ResponseEntity.ok(ApiResponse.ok(payrollService.getSalaryStructureByEmployee(employeeId)));
    }

    @PostMapping("/salary-structures")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public ResponseEntity<ApiResponse<SalaryStructureDto>> upsertSalaryStructure(
            @Valid @RequestBody SalaryStructureDto.Request request
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Salary structure saved successfully",
                payrollService.upsertSalaryStructure(request)));
    }

    // --- Payroll Records ---

    @GetMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public ResponseEntity<ApiResponse<List<PayrollDto>>> searchPayrolls(
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) Integer month,
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) PayrollStatus status
    ) {
        return ResponseEntity.ok(ApiResponse.ok(payrollService.searchPayrolls(year, month, departmentId, status)));
    }

    @PostMapping("/generate")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public ResponseEntity<ApiResponse<PayrollDto>> generateSinglePayroll(
            @Valid @RequestBody PayrollDto.GenerateRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Payroll generated successfully", payrollService.generateSinglePayroll(request)));
    }

    @PostMapping("/generate-bulk")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public ResponseEntity<ApiResponse<Map<String, Object>>> generateBulkPayroll(
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) Integer month
    ) {
        LocalDate now = LocalDate.now();
        int y = year != null ? year : now.getYear();
        int m = month != null ? month : now.getMonthValue();
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Monthly payroll batch processed", payrollService.generateMonthlyBulkPayroll(y, m)));
    }

    @PatchMapping("/{id}/pay")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public ResponseEntity<ApiResponse<PayrollDto>> markAsPaid(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Payroll marked as paid", payrollService.markPayrollAsPaid(id)));
    }

    // --- Payslips ---

    @GetMapping("/payslips/me")
    public ResponseEntity<ApiResponse<List<PayslipDto>>> getMyPayslips() {
        return ResponseEntity.ok(ApiResponse.ok(payrollService.getMyPayslips()));
    }

    @GetMapping("/payslips/employee/{employeeId}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public ResponseEntity<ApiResponse<List<PayslipDto>>> getEmployeePayslips(@PathVariable Long employeeId) {
        return ResponseEntity.ok(ApiResponse.ok(payrollService.getEmployeePayslips(employeeId)));
    }

    @GetMapping("/payslips/{id}")
    public ResponseEntity<ApiResponse<PayslipDto>> getPayslipById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(payrollService.getPayslipById(id)));
    }
}
