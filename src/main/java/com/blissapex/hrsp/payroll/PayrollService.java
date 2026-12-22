package com.blissapex.hrsp.payroll;

import com.blissapex.hrsp.attendance.Attendance;
import com.blissapex.hrsp.attendance.AttendanceRepository;
import com.blissapex.hrsp.attendance.AttendanceStatus;
import com.blissapex.hrsp.common.AuditLogService;
import com.blissapex.hrsp.config.CompanySettings;
import com.blissapex.hrsp.config.CompanySettingsService;
import com.blissapex.hrsp.employee.Employee;
import com.blissapex.hrsp.employee.EmployeeRepository;
import com.blissapex.hrsp.exception.BadRequestException;
import com.blissapex.hrsp.exception.DuplicateResourceException;
import com.blissapex.hrsp.exception.ForbiddenException;
import com.blissapex.hrsp.exception.ResourceNotFoundException;
import com.blissapex.hrsp.leave.LeaveRequest;
import com.blissapex.hrsp.leave.LeaveRequestRepository;
import com.blissapex.hrsp.notification.NotificationService;
import com.blissapex.hrsp.notification.NotificationType;
import com.blissapex.hrsp.security.SecurityUtils;
import com.blissapex.hrsp.user.Role;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class PayrollService {

    private final SalaryStructureRepository salaryStructureRepository;
    private final PayrollRepository payrollRepository;
    private final PayslipRepository payslipRepository;
    private final EmployeeRepository employeeRepository;
    private final AttendanceRepository attendanceRepository;
    private final LeaveRequestRepository leaveRequestRepository;
    private final CompanySettingsService companySettingsService;
    private final NotificationService notificationService;
    private final AuditLogService auditLogService;

    // --- Salary Structures ---

    @Transactional(readOnly = true)
    public List<SalaryStructureDto> getAllSalaryStructures() {
        return salaryStructureRepository.findAllWithDetails().stream()
                .map(SalaryStructureDto::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public SalaryStructureDto getMySalaryStructure() {
        Long empId = SecurityUtils.getCurrentEmployeeId();
        if (empId == null) {
            throw new ResourceNotFoundException("No employee profile is linked to your account");
        }
        SalaryStructure ss = salaryStructureRepository.findByEmployeeIdWithDetails(empId)
                .orElseThrow(() -> new ResourceNotFoundException("Salary structure has not been configured yet"));
        return SalaryStructureDto.from(ss);
    }

    @Transactional(readOnly = true)
    public SalaryStructureDto getSalaryStructureByEmployee(Long employeeId) {
        SalaryStructure ss = salaryStructureRepository.findByEmployeeIdWithDetails(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException("SalaryStructure", "employeeId", employeeId));
        return SalaryStructureDto.from(ss);
    }

    @Transactional
    public SalaryStructureDto upsertSalaryStructure(SalaryStructureDto.Request request) {
        Employee employee = employeeRepository.findById(request.getEmployeeId())
                .orElseThrow(() -> new ResourceNotFoundException("Employee", "id", request.getEmployeeId()));

        SalaryStructure ss = salaryStructureRepository.findByEmployeeId(employee.getId())
                .orElseGet(() -> SalaryStructure.builder().employee(employee).build());

        BigDecimal basic = nonNegative(request.getBasicSalary());
        BigDecimal hra = nonNegative(request.getHra());
        BigDecimal transport = nonNegative(request.getTransportAllowance());
        BigDecimal medical = nonNegative(request.getMedicalAllowance());
        BigDecimal special = nonNegative(request.getSpecialAllowance());

        BigDecimal pf = nonNegative(request.getProvidentFund());
        BigDecimal pt = nonNegative(request.getProfessionalTax());
        BigDecimal tax = nonNegative(request.getTaxDeduction());
        BigDecimal other = nonNegative(request.getOtherDeductions());

        BigDecimal gross = basic.add(hra).add(transport).add(medical).add(special);
        BigDecimal deductions = pf.add(pt).add(tax).add(other);
        if (deductions.compareTo(gross) > 0) {
            throw new BadRequestException("Total deductions cannot exceed gross salary");
        }
        BigDecimal net = gross.subtract(deductions);

        ss.setBasicSalary(basic);
        ss.setHra(hra);
        ss.setTransportAllowance(transport);
        ss.setMedicalAllowance(medical);
        ss.setSpecialAllowance(special);
        ss.setProvidentFund(pf);
        ss.setProfessionalTax(pt);
        ss.setTaxDeduction(tax);
        ss.setOtherDeductions(other);
        ss.setGrossSalary(gross);
        ss.setNetSalary(net);
        ss.setEffectiveFrom(request.getEffectiveFrom());
        ss.setActive(request.isActive());

        SalaryStructure saved = salaryStructureRepository.save(ss);
        auditLogService.log("UPSERT_SALARY_STRUCTURE", "SalaryStructure", saved.getId(),
                "Saved salary structure for " + employee.getEmployeeCode() + " (Gross=" + gross + ", Net=" + net + ")");
        return SalaryStructureDto.from(salaryStructureRepository.findByEmployeeIdWithDetails(employee.getId()).orElse(saved));
    }

    // --- Payroll Generation & Processing ---

    @Transactional(readOnly = true)
    public List<PayrollDto> searchPayrolls(Integer year, Integer month, Long departmentId, PayrollStatus status) {
        return payrollRepository.search(year, month, departmentId, status, null).stream()
                .map(p -> PayrollDto.from(p, payslipRepository.findByPayrollId(p.getId()).map(Payslip::getId).orElse(null)))
                .toList();
    }

    @Transactional
    public PayrollDto generateSinglePayroll(PayrollDto.GenerateRequest request) {
        if (request.getEmployeeId() == null) {
            throw new BadRequestException("Employee ID is required for single payroll generation");
        }
        Employee employee = employeeRepository.findById(request.getEmployeeId())
                .orElseThrow(() -> new ResourceNotFoundException("Employee", "id", request.getEmployeeId()));

        if (payrollRepository.existsByEmployeeIdAndYearAndMonth(employee.getId(), request.getYear(), request.getMonth())) {
            throw new DuplicateResourceException("Payroll record already exists for "
                    + employee.getEmployeeCode() + " for " + request.getYear() + "-" + String.format("%02d", request.getMonth()));
        }

        SalaryStructure ss = salaryStructureRepository.findByEmployeeIdWithDetails(employee.getId())
                .orElseThrow(() -> new BadRequestException("No salary structure configured for " + employee.getFullName()));
        if (!ss.isActive()) {
            throw new BadRequestException("Salary structure is inactive for " + employee.getFullName());
        }

        Payroll saved = createPayrollAndPayslip(employee, ss, request.getYear(), request.getMonth(),
                nonNegative(request.getBonus()), request.getNotes());
        Long payslipId = payslipRepository.findByPayrollId(saved.getId()).map(Payslip::getId).orElse(null);
        return PayrollDto.from(saved, payslipId);
    }

    @Transactional
    public Map<String, Object> generateMonthlyBulkPayroll(int year, int month) {
        List<SalaryStructure> activeStructures = salaryStructureRepository.findAllActiveEmployeeStructures();
        List<PayrollDto> created = new ArrayList<>();
        int skipped = 0;

        for (SalaryStructure ss : activeStructures) {
            Employee emp = ss.getEmployee();
            if (payrollRepository.existsByEmployeeIdAndYearAndMonth(emp.getId(), year, month)) {
                skipped++;
                continue;
            }
            Payroll saved = createPayrollAndPayslip(emp, ss, year, month, BigDecimal.ZERO, "Monthly bulk payroll run");
            Long payslipId = payslipRepository.findByPayrollId(saved.getId()).map(Payslip::getId).orElse(null);
            created.add(PayrollDto.from(saved, payslipId));
        }

        auditLogService.log("BULK_GENERATE_PAYROLL", "Payroll", null,
                "Bulk generated payroll for " + year + "-" + String.format("%02d", month)
                        + ": created=" + created.size() + ", skipped=" + skipped);

        return Map.of(
                "year", year,
                "month", month,
                "createdCount", created.size(),
                "skippedCount", skipped,
                "records", created
        );
    }

    @Transactional
    public PayrollDto markPayrollAsPaid(Long payrollId) {
        Payroll payroll = payrollRepository.findById(payrollId)
                .orElseThrow(() -> new ResourceNotFoundException("Payroll", "id", payrollId));

        if (payroll.getStatus() == PayrollStatus.PAID) {
            throw new BadRequestException("Payroll is already marked as PAID");
        }

        payroll.setStatus(PayrollStatus.PAID);
        payroll.setPaidAt(LocalDateTime.now());
        Payroll saved = payrollRepository.save(payroll);

        auditLogService.log("MARK_PAYROLL_PAID", "Payroll", saved.getId(),
                "Marked payroll #" + saved.getId() + " as PAID for " + saved.getEmployee().getEmployeeCode());

        if (saved.getEmployee().getUser() != null) {
            notificationService.notifyUser(
                    saved.getEmployee().getUser(),
                    "Salary Credited (" + saved.getYear() + "-" + String.format("%02d", saved.getMonth()) + ")",
                    "Your net salary of " + saved.getNetSalary() + " has been marked as paid. View your payslip in Payroll.",
                    NotificationType.PAYROLL,
                    "Payroll",
                    saved.getId()
            );
        }

        Long payslipId = payslipRepository.findByPayrollId(saved.getId()).map(Payslip::getId).orElse(null);
        return PayrollDto.from(saved, payslipId);
    }

    // --- Payslips ---

    @Transactional(readOnly = true)
    public List<PayslipDto> getMyPayslips() {
        Long empId = SecurityUtils.getCurrentEmployeeId();
        if (empId == null) {
            return List.of();
        }
        return payslipRepository.findByEmployeeIdOrderByPeriodDesc(empId).stream()
                .map(PayslipDto::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<PayslipDto> getEmployeePayslips(Long employeeId) {
        return payslipRepository.findByEmployeeIdOrderByPeriodDesc(employeeId).stream()
                .map(PayslipDto::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public PayslipDto getPayslipById(Long id) {
        Payslip ps = payslipRepository.findByIdWithDetails(id)
                .orElseThrow(() -> new ResourceNotFoundException("Payslip", "id", id));
        Role role = SecurityUtils.getCurrentRole();
        Long currentEmpId = SecurityUtils.getCurrentEmployeeId();
        if (role != Role.SUPER_ADMIN && role != Role.HR_ADMIN
                && (currentEmpId == null || !ps.getEmployee().getId().equals(currentEmpId))) {
            throw new ForbiddenException("You can only access your own payslips");
        }
        return PayslipDto.from(ps);
    }

    private Payroll createPayrollAndPayslip(
            Employee employee,
            SalaryStructure ss,
            int year,
            int month,
            BigDecimal bonus,
            String notes
    ) {
        CompanySettings settings = companySettingsService.getOrCreateEntity();
        int standardWorkingDays = settings.getStandardWorkingDays();

        YearMonth ym = YearMonth.of(year, month);
        LocalDate start = ym.atDay(1);
        LocalDate end = ym.atEndOfMonth();

        List<Attendance> attendanceList = attendanceRepository
                .findByEmployeeIdAndAttendanceDateBetweenOrderByAttendanceDateDesc(employee.getId(), start, end);
        int presentDays = (int) attendanceList.stream()
                .filter(a -> a.getStatus() == AttendanceStatus.PRESENT
                        || a.getStatus() == AttendanceStatus.LATE
                        || a.getStatus() == AttendanceStatus.HALF_DAY)
                .count();

        List<LeaveRequest> approvedLeaves = leaveRequestRepository
                .findApprovedLeavesInPeriod(employee.getId(), start, end);
        int paidLeaveDays = 0;
        int unpaidLeaveDays = 0;
        for (LeaveRequest lr : approvedLeaves) {
            LocalDate overlapStart = lr.getStartDate().isBefore(start) ? start : lr.getStartDate();
            LocalDate overlapEnd = lr.getEndDate().isAfter(end) ? end : lr.getEndDate();
            int days = (int) ChronoUnit.DAYS.between(overlapStart, overlapEnd) + 1;
            if (lr.getLeaveType().isPaid()) {
                paidLeaveDays += days;
            } else {
                unpaidLeaveDays += days;
            }
        }

        BigDecimal perDayGross = ss.getGrossSalary()
                .divide(BigDecimal.valueOf(standardWorkingDays), 2, RoundingMode.HALF_UP);
        BigDecimal unpaidLeaveDeduction = perDayGross.multiply(BigDecimal.valueOf(unpaidLeaveDays))
                .setScale(2, RoundingMode.HALF_UP);

        BigDecimal grossWithBonus = ss.getGrossSalary().add(bonus);
        BigDecimal totalDeductions = ss.totalFixedDeductions().add(unpaidLeaveDeduction);
        BigDecimal netSalary = grossWithBonus.subtract(totalDeductions).max(BigDecimal.ZERO);

        String actor = SecurityUtils.getCurrentUser().getFullName();
        LocalDateTime now = LocalDateTime.now();

        Payroll payroll = Payroll.builder()
                .employee(employee)
                .year(year)
                .month(month)
                .workingDays(standardWorkingDays)
                .presentDays(presentDays)
                .leaveDays(paidLeaveDays + unpaidLeaveDays)
                .unpaidLeaveDays(unpaidLeaveDays)
                .basicSalary(ss.getBasicSalary())
                .totalAllowances(ss.totalAllowances())
                .bonus(bonus)
                .unpaidLeaveDeduction(unpaidLeaveDeduction)
                .totalDeductions(totalDeductions)
                .grossSalary(grossWithBonus)
                .netSalary(netSalary)
                .status(PayrollStatus.PROCESSED)
                .processedBy(actor)
                .processedAt(now)
                .notes(notes)
                .build();

        Payroll savedPayroll = payrollRepository.save(payroll);

        String payslipNumber = String.format("PS-%d%02d-%04d", year, month, employee.getId());
        Payslip payslip = Payslip.builder()
                .payroll(savedPayroll)
                .employee(employee)
                .payslipNumber(payslipNumber)
                .year(year)
                .month(month)
                .generatedAt(now)
                .basicSalary(ss.getBasicSalary())
                .hra(ss.getHra())
                .transportAllowance(ss.getTransportAllowance())
                .medicalAllowance(ss.getMedicalAllowance())
                .specialAllowance(ss.getSpecialAllowance())
                .bonus(bonus)
                .grossSalary(grossWithBonus)
                .providentFund(ss.getProvidentFund())
                .professionalTax(ss.getProfessionalTax())
                .taxDeduction(ss.getTaxDeduction())
                .otherDeductions(ss.getOtherDeductions())
                .unpaidLeaveDeduction(unpaidLeaveDeduction)
                .totalDeductions(totalDeductions)
                .netSalary(netSalary)
                .build();
        payslipRepository.save(payslip);

        auditLogService.log("GENERATE_PAYROLL", "Payroll", savedPayroll.getId(),
                "Generated payroll & payslip " + payslipNumber + " for " + employee.getEmployeeCode());

        if (employee.getUser() != null) {
            notificationService.notifyUser(
                    employee.getUser(),
                    "Payslip Generated (" + year + "-" + String.format("%02d", month) + ")",
                    "Your payslip " + payslipNumber + " is ready. Net Pay: " + netSalary,
                    NotificationType.PAYROLL,
                    "Payslip",
                    payslip.getId()
            );
        }

        return savedPayroll;
    }

    private BigDecimal nonNegative(BigDecimal value) {
        return value != null ? value : BigDecimal.ZERO;
    }
}
