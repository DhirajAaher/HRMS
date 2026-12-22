package com.blissapex.hrsp.dashboard;

import com.blissapex.hrsp.attendance.AttendanceDto;
import com.blissapex.hrsp.attendance.AttendanceService;
import com.blissapex.hrsp.attendance.AttendanceSummaryDto;
import com.blissapex.hrsp.common.ApiResponse;
import com.blissapex.hrsp.department.DepartmentDto;
import com.blissapex.hrsp.department.DepartmentService;
import com.blissapex.hrsp.employee.EmployeeDto;
import com.blissapex.hrsp.employee.EmployeeService;
import com.blissapex.hrsp.employee.EmploymentStatus;
import com.blissapex.hrsp.leave.LeaveRequestDto;
import com.blissapex.hrsp.leave.LeaveService;
import com.blissapex.hrsp.leave.LeaveStatus;
import com.blissapex.hrsp.payroll.PayrollDto;
import com.blissapex.hrsp.payroll.PayrollService;
import com.blissapex.hrsp.payroll.PayrollStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/reports")
@RequiredArgsConstructor
public class ReportController {

    private final EmployeeService employeeService;
    private final AttendanceService attendanceService;
    private final LeaveService leaveService;
    private final PayrollService payrollService;
    private final DepartmentService departmentService;

    @GetMapping("/employees")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public ResponseEntity<ApiResponse<Map<String, Object>>> employeeReport(
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) EmploymentStatus status
    ) {
        List<EmployeeDto> rows = employeeService.searchEmployees(null, departmentId, null, status, null, 0, 500)
                .getContent();
        long activeCount = rows.stream().filter(e -> e.getStatus() == EmploymentStatus.ACTIVE).count();
        long inactiveCount = rows.stream().filter(e -> e.getStatus() == EmploymentStatus.INACTIVE).count();
        long onLeaveCount = rows.stream().filter(e -> e.getStatus() == EmploymentStatus.ON_LEAVE).count();

        Map<String, Object> report = new LinkedHashMap<>();
        report.put("totalCount", rows.size());
        report.put("activeCount", activeCount);
        report.put("inactiveCount", inactiveCount);
        report.put("onLeaveCount", onLeaveCount);
        report.put("rows", rows);
        return ResponseEntity.ok(ApiResponse.ok(report));
    }

    @GetMapping("/attendance")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN', 'MANAGER')")
    public ResponseEntity<ApiResponse<Map<String, Object>>> attendanceReport(
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) Integer month,
            @RequestParam(required = false) Long departmentId
    ) {
        LocalDate now = LocalDate.now();
        int y = year != null ? year : now.getYear();
        int m = month != null ? month : now.getMonthValue();
        AttendanceSummaryDto summary = attendanceService.getMonthlySummary(y, m, null, departmentId);
        List<AttendanceDto> rows = attendanceService.getMonthlyAttendance(y, m, null, departmentId);

        Map<String, Object> report = new LinkedHashMap<>();
        report.put("summary", summary);
        report.put("rows", rows);
        return ResponseEntity.ok(ApiResponse.ok(report));
    }

    @GetMapping("/leaves")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN', 'MANAGER')")
    public ResponseEntity<ApiResponse<Map<String, Object>>> leaveReport(
            @RequestParam(required = false) LeaveStatus status,
            @RequestParam(required = false) Long departmentId
    ) {
        List<LeaveRequestDto> rows = leaveService.searchLeaveRequests(status, null, departmentId, null, false, 0, 500)
                .getContent();
        long pending = rows.stream().filter(r -> r.getStatus() == LeaveStatus.PENDING).count();
        long approved = rows.stream().filter(r -> r.getStatus() == LeaveStatus.APPROVED).count();
        long rejected = rows.stream().filter(r -> r.getStatus() == LeaveStatus.REJECTED).count();
        int totalDaysApproved = rows.stream()
                .filter(r -> r.getStatus() == LeaveStatus.APPROVED)
                .mapToInt(LeaveRequestDto::getTotalDays)
                .sum();

        Map<String, Object> report = new LinkedHashMap<>();
        report.put("totalRequests", rows.size());
        report.put("pendingCount", pending);
        report.put("approvedCount", approved);
        report.put("rejectedCount", rejected);
        report.put("totalApprovedDays", totalDaysApproved);
        report.put("rows", rows);
        return ResponseEntity.ok(ApiResponse.ok(report));
    }

    @GetMapping("/payroll")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public ResponseEntity<ApiResponse<Map<String, Object>>> payrollReport(
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) Integer month,
            @RequestParam(required = false) Long departmentId
    ) {
        List<PayrollDto> rows = payrollService.searchPayrolls(year, month, departmentId, null);
        BigDecimal totalGross = rows.stream().map(PayrollDto::getGrossSalary).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalDeductions = rows.stream().map(PayrollDto::getTotalDeductions).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalNet = rows.stream().map(PayrollDto::getNetSalary).reduce(BigDecimal.ZERO, BigDecimal::add);
        long paidCount = rows.stream().filter(p -> p.getStatus() == PayrollStatus.PAID).count();

        Map<String, Object> report = new LinkedHashMap<>();
        report.put("totalRecords", rows.size());
        report.put("paidCount", paidCount);
        report.put("totalGross", totalGross);
        report.put("totalDeductions", totalDeductions);
        report.put("totalNet", totalNet);
        report.put("rows", rows);
        return ResponseEntity.ok(ApiResponse.ok(report));
    }

    @GetMapping("/departments")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public ResponseEntity<ApiResponse<Map<String, Object>>> departmentReport() {
        List<DepartmentDto> departments = departmentService.getAllDepartments(null, null);
        long totalEmployees = departments.stream().mapToLong(DepartmentDto::getEmployeeCount).sum();
        Map<String, Object> report = new LinkedHashMap<>();
        report.put("totalDepartments", departments.size());
        report.put("totalActiveEmployees", totalEmployees);
        report.put("rows", departments);
        return ResponseEntity.ok(ApiResponse.ok(report));
    }
}
