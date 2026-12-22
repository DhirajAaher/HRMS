package com.blissapex.hrsp.attendance;

import com.blissapex.hrsp.common.AuditLogService;
import com.blissapex.hrsp.config.CompanySettings;
import com.blissapex.hrsp.config.CompanySettingsService;
import com.blissapex.hrsp.employee.Employee;
import com.blissapex.hrsp.employee.EmployeeRepository;
import com.blissapex.hrsp.exception.BadRequestException;
import com.blissapex.hrsp.exception.DuplicateResourceException;
import com.blissapex.hrsp.exception.ForbiddenException;
import com.blissapex.hrsp.exception.ResourceNotFoundException;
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
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AttendanceService {

    private final AttendanceRepository attendanceRepository;
    private final EmployeeRepository employeeRepository;
    private final CompanySettingsService companySettingsService;
    private final NotificationService notificationService;
    private final AuditLogService auditLogService;

    @Transactional
    public AttendanceDto checkIn(CheckInRequest request) {
        Employee employee = requireCurrentEmployee();
        LocalDate today = LocalDate.now();
        LocalTime now = LocalTime.now().truncatedTo(ChronoUnit.SECONDS);

        if (attendanceRepository.existsByEmployeeIdAndAttendanceDate(employee.getId(), today)) {
            throw new DuplicateResourceException("You have already checked in today (" + today + ")");
        }

        CompanySettings settings = companySettingsService.getOrCreateEntity();
        LocalTime graceCutoff = settings.getWorkStartTime().plusMinutes(settings.getGracePeriodMinutes());
        boolean isLate = now.isAfter(graceCutoff);
        int lateMinutes = isLate
                ? (int) Math.max(0, ChronoUnit.MINUTES.between(settings.getWorkStartTime(), now))
                : 0;

        Attendance attendance = Attendance.builder()
                .employee(employee)
                .attendanceDate(today)
                .checkInTime(now)
                .late(isLate)
                .lateMinutes(lateMinutes)
                .status(isLate ? AttendanceStatus.LATE : AttendanceStatus.PRESENT)
                .remarks(request != null ? request.getRemarks() : null)
                .build();

        Attendance saved = attendanceRepository.save(attendance);
        auditLogService.log("ATTENDANCE_CHECK_IN", "Attendance", saved.getId(),
                employee.getEmployeeCode() + " checked in at " + now + (isLate ? " (Late by " + lateMinutes + "m)" : ""));

        if (isLate && employee.getUser() != null) {
            notificationService.notifyUser(
                    employee.getUser(),
                    "Late Check-In Recorded",
                    "You checked in at " + now + " (" + lateMinutes + " minutes past shift start).",
                    NotificationType.ATTENDANCE,
                    "Attendance",
                    saved.getId()
            );
        }
        return AttendanceDto.from(saved);
    }

    @Transactional
    public AttendanceDto checkOut(CheckOutRequest request) {
        Employee employee = requireCurrentEmployee();
        LocalDate today = LocalDate.now();
        LocalTime now = LocalTime.now().truncatedTo(ChronoUnit.SECONDS);

        Attendance attendance = attendanceRepository.findByEmployeeIdAndAttendanceDate(employee.getId(), today)
                .orElseThrow(() -> new BadRequestException("No check-in record found for today (" + today + ")"));

        if (attendance.getCheckInTime() == null) {
            throw new BadRequestException("Cannot check out without a check-in time");
        }
        if (attendance.getCheckOutTime() != null) {
            throw new DuplicateResourceException("You have already checked out today");
        }

        CompanySettings settings = companySettingsService.getOrCreateEntity();
        BigDecimal hours = computeHours(attendance.getCheckInTime(), now);
        attendance.setCheckOutTime(now);
        attendance.setWorkingHours(hours);

        if (hours.compareTo(settings.getHalfDayHoursThreshold()) < 0) {
            attendance.setStatus(AttendanceStatus.HALF_DAY);
        }
        if (request != null && request.getRemarks() != null && !request.getRemarks().isBlank()) {
            String existing = attendance.getRemarks();
            attendance.setRemarks(existing == null || existing.isBlank()
                    ? request.getRemarks()
                    : existing + " | Out: " + request.getRemarks());
        }

        Attendance saved = attendanceRepository.save(attendance);
        auditLogService.log("ATTENDANCE_CHECK_OUT", "Attendance", saved.getId(),
                employee.getEmployeeCode() + " checked out at " + now + " (" + hours + " hrs)");
        return AttendanceDto.from(saved);
    }

    @Transactional(readOnly = true)
    public AttendanceDto getMyTodayAttendance() {
        Long empId = SecurityUtils.getCurrentEmployeeId();
        if (empId == null) {
            return null;
        }
        return attendanceRepository.findByEmployeeIdAndAttendanceDate(empId, LocalDate.now())
                .map(AttendanceDto::from)
                .orElse(null);
    }

    @Transactional(readOnly = true)
    public List<AttendanceDto> getDailyAttendance(LocalDate date, Long departmentId) {
        LocalDate targetDate = date != null ? date : LocalDate.now();
        Role role = SecurityUtils.getCurrentRole();
        Long currentEmpId = SecurityUtils.getCurrentEmployeeId();

        Long scopeManagerId = null;
        Long selfEmployeeId = null;
        if (role == Role.MANAGER) {
            if (currentEmpId == null) return List.of();
            scopeManagerId = currentEmpId;
        } else if (role == Role.EMPLOYEE) {
            if (currentEmpId == null) return List.of();
            selfEmployeeId = currentEmpId;
        }

        return attendanceRepository.findDailyAttendance(targetDate, departmentId, scopeManagerId, selfEmployeeId)
                .stream()
                .map(AttendanceDto::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AttendanceDto> getMonthlyAttendance(int year, int month, Long employeeId, Long departmentId) {
        YearMonth ym = YearMonth.of(year, month);
        LocalDate start = ym.atDay(1);
        LocalDate end = ym.atEndOfMonth();

        Role role = SecurityUtils.getCurrentRole();
        Long currentEmpId = SecurityUtils.getCurrentEmployeeId();
        Long effectiveEmployeeId = employeeId;
        Long scopeManagerId = null;

        if (role == Role.EMPLOYEE) {
            if (currentEmpId == null) return List.of();
            if (employeeId != null && !employeeId.equals(currentEmpId)) {
                throw new ForbiddenException("Employees can only view their own attendance history");
            }
            effectiveEmployeeId = currentEmpId;
        } else if (role == Role.MANAGER) {
            if (currentEmpId == null) return List.of();
            if (employeeId != null && !employeeId.equals(currentEmpId)) {
                Employee target = employeeRepository.findByIdWithDetails(employeeId)
                        .orElseThrow(() -> new ResourceNotFoundException("Employee", "id", employeeId));
                if (!target.isManagedBy(currentEmpId)) {
                    throw new ForbiddenException("Managers can only view attendance for their assigned team");
                }
            }
            scopeManagerId = currentEmpId;
        }

        return attendanceRepository.findByDateRange(start, end, effectiveEmployeeId, departmentId, scopeManagerId)
                .stream()
                .map(AttendanceDto::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public AttendanceSummaryDto getMonthlySummary(int year, int month, Long employeeId, Long departmentId) {
        List<AttendanceDto> records = getMonthlyAttendance(year, month, employeeId, departmentId);
        long present = records.stream().filter(a -> a.getStatus() == AttendanceStatus.PRESENT).count();
        long late = records.stream().filter(a -> a.getStatus() == AttendanceStatus.LATE).count();
        long half = records.stream().filter(a -> a.getStatus() == AttendanceStatus.HALF_DAY).count();
        long absent = records.stream().filter(a -> a.getStatus() == AttendanceStatus.ABSENT).count();
        long onLeave = records.stream().filter(a -> a.getStatus() == AttendanceStatus.ON_LEAVE).count();

        BigDecimal totalHours = records.stream()
                .map(AttendanceDto::getWorkingHours)
                .filter(h -> h != null)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        long workedDays = records.stream().filter(a -> a.getWorkingHours() != null).count();
        BigDecimal avgHours = workedDays > 0
                ? totalHours.divide(BigDecimal.valueOf(workedDays), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        return AttendanceSummaryDto.builder()
                .year(year)
                .month(month)
                .totalRecords(records.size())
                .presentDays(present)
                .lateDays(late)
                .halfDays(half)
                .absentDays(absent)
                .onLeaveDays(onLeave)
                .totalWorkingHours(totalHours)
                .averageWorkingHours(avgHours)
                .build();
    }

    @Transactional
    public AttendanceDto recordManualAttendance(AttendanceManualRequest request) {
        Employee employee = employeeRepository.findById(request.getEmployeeId())
                .orElseThrow(() -> new ResourceNotFoundException("Employee", "id", request.getEmployeeId()));

        if (request.getCheckInTime() != null && request.getCheckOutTime() != null
                && request.getCheckOutTime().isBefore(request.getCheckInTime())) {
            throw new BadRequestException("Check-out time cannot be before check-in time");
        }

        Attendance attendance = attendanceRepository
                .findByEmployeeIdAndAttendanceDate(employee.getId(), request.getAttendanceDate())
                .orElseGet(() -> Attendance.builder()
                        .employee(employee)
                        .attendanceDate(request.getAttendanceDate())
                        .build());

        attendance.setCheckInTime(request.getCheckInTime());
        attendance.setCheckOutTime(request.getCheckOutTime());
        attendance.setStatus(request.getStatus());
        attendance.setRemarks(request.getRemarks());

        if (request.getCheckInTime() != null) {
            CompanySettings settings = companySettingsService.getOrCreateEntity();
            LocalTime cutoff = settings.getWorkStartTime().plusMinutes(settings.getGracePeriodMinutes());
            boolean isLate = request.getCheckInTime().isAfter(cutoff);
            attendance.setLate(isLate || request.getStatus() == AttendanceStatus.LATE);
            attendance.setLateMinutes(isLate
                    ? (int) Math.max(0, ChronoUnit.MINUTES.between(settings.getWorkStartTime(), request.getCheckInTime()))
                    : 0);
        } else {
            attendance.setLate(false);
            attendance.setLateMinutes(0);
        }

        if (request.getCheckInTime() != null && request.getCheckOutTime() != null) {
            attendance.setWorkingHours(computeHours(request.getCheckInTime(), request.getCheckOutTime()));
        } else {
            attendance.setWorkingHours(null);
        }

        Attendance saved = attendanceRepository.save(attendance);
        auditLogService.log("MANUAL_ATTENDANCE", "Attendance", saved.getId(),
                "Recorded manual attendance for " + employee.getEmployeeCode()
                        + " on " + request.getAttendanceDate() + " as " + request.getStatus());
        return AttendanceDto.from(saved);
    }

    private BigDecimal computeHours(LocalTime checkIn, LocalTime checkOut) {
        long minutes = Math.max(0, ChronoUnit.MINUTES.between(checkIn, checkOut));
        return BigDecimal.valueOf(minutes)
                .divide(BigDecimal.valueOf(60), 2, RoundingMode.HALF_UP);
    }

    private Employee requireCurrentEmployee() {
        Long employeeId = SecurityUtils.getCurrentEmployeeId();
        if (employeeId == null) {
            throw new BadRequestException("No employee profile is linked to your account");
        }
        return employeeRepository.findById(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException("Employee", "id", employeeId));
    }
}
