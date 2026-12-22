package com.blissapex.hrsp.dashboard;

import com.blissapex.hrsp.attendance.Attendance;
import com.blissapex.hrsp.attendance.AttendanceRepository;
import com.blissapex.hrsp.attendance.AttendanceStatus;
import com.blissapex.hrsp.common.AuditLogRepository;
import com.blissapex.hrsp.department.Department;
import com.blissapex.hrsp.department.DepartmentRepository;
import com.blissapex.hrsp.employee.Employee;
import com.blissapex.hrsp.employee.EmployeeRepository;
import com.blissapex.hrsp.employee.EmploymentStatus;
import com.blissapex.hrsp.leave.LeaveBalance;
import com.blissapex.hrsp.leave.LeaveBalanceRepository;
import com.blissapex.hrsp.leave.LeaveRequestRepository;
import com.blissapex.hrsp.leave.LeaveStatus;
import com.blissapex.hrsp.notification.NotificationRepository;
import com.blissapex.hrsp.payroll.Payroll;
import com.blissapex.hrsp.payroll.PayrollRepository;
import com.blissapex.hrsp.payroll.PayrollStatus;
import com.blissapex.hrsp.payroll.Payslip;
import com.blissapex.hrsp.payroll.PayslipRepository;
import com.blissapex.hrsp.recruitment.ApplicationRepository;
import com.blissapex.hrsp.recruitment.ApplicationStatus;
import com.blissapex.hrsp.recruitment.JobOpeningRepository;
import com.blissapex.hrsp.recruitment.JobStatus;
import com.blissapex.hrsp.security.SecurityUtils;
import com.blissapex.hrsp.user.Role;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private final EmployeeRepository employeeRepository;
    private final DepartmentRepository departmentRepository;
    private final AttendanceRepository attendanceRepository;
    private final LeaveRequestRepository leaveRequestRepository;
    private final LeaveBalanceRepository leaveBalanceRepository;
    private final PayrollRepository payrollRepository;
    private final PayslipRepository payslipRepository;
    private final JobOpeningRepository jobOpeningRepository;
    private final ApplicationRepository applicationRepository;
    private final NotificationRepository notificationRepository;
    private final AuditLogRepository auditLogRepository;

    private static final DateTimeFormatter LABEL_FMT = DateTimeFormatter.ofPattern("dd MMM");
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");

    @Transactional(readOnly = true)
    public DashboardDto getDashboard() {
        Role role = SecurityUtils.getCurrentRole();
        Long userId = SecurityUtils.getCurrentUserId();
        Long empId = SecurityUtils.getCurrentEmployeeId();
        LocalDate today = LocalDate.now();
        long unread = notificationRepository.countByRecipientIdAndReadFalse(userId);

        if (role == Role.EMPLOYEE) {
            return buildEmployeeDashboard(role, userId, empId, today, unread);
        }
        if (role == Role.MANAGER) {
            return buildManagerDashboard(role, userId, empId, today, unread);
        }
        return buildAdminDashboard(role, today, unread);
    }

    private DashboardDto buildAdminDashboard(Role role, LocalDate today, long unread) {
        long totalEmp = employeeRepository.count();
        long activeEmp = employeeRepository.countByStatus(EmploymentStatus.ACTIVE);
        long onLeaveEmp = employeeRepository.countByStatus(EmploymentStatus.ON_LEAVE);
        long inactiveEmp = employeeRepository.countByStatus(EmploymentStatus.INACTIVE)
                + employeeRepository.countByStatus(EmploymentStatus.TERMINATED);

        List<Attendance> todayAttendance = attendanceRepository.findDailyAttendance(today, null, null, null);
        long presentToday = todayAttendance.stream()
                .filter(a -> a.getStatus() == AttendanceStatus.PRESENT
                        || a.getStatus() == AttendanceStatus.LATE
                        || a.getStatus() == AttendanceStatus.HALF_DAY)
                .count();
        long lateToday = todayAttendance.stream()
                .filter(a -> a.getStatus() == AttendanceStatus.LATE || a.isLate())
                .count();
        long explicitAbsent = todayAttendance.stream()
                .filter(a -> a.getStatus() == AttendanceStatus.ABSENT)
                .count();
        long absentToday = Math.max(explicitAbsent, Math.max(0, activeEmp - presentToday));

        long pendingLeaves = leaveRequestRepository.countByStatus(LeaveStatus.PENDING);
        long openJobs = jobOpeningRepository.countByStatus(JobStatus.OPEN);
        long activeApps = applicationRepository.countByStatusNotIn(
                List.of(ApplicationStatus.REJECTED, ApplicationStatus.WITHDRAWN, ApplicationStatus.HIRED));

        List<Payroll> monthlyPayroll = payrollRepository.search(today.getYear(), today.getMonthValue(), null, null, null);
        BigDecimal payrollTotal = monthlyPayroll.stream()
                .map(Payroll::getNetSalary)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        long paidCount = monthlyPayroll.stream().filter(p -> p.getStatus() == PayrollStatus.PAID).count();

        Map<Long, Long> presentByDept = todayAttendance.stream()
                .filter(a -> a.getEmployee().getDepartment() != null
                        && (a.getStatus() == AttendanceStatus.PRESENT
                        || a.getStatus() == AttendanceStatus.LATE
                        || a.getStatus() == AttendanceStatus.HALF_DAY))
                .collect(Collectors.groupingBy(a -> a.getEmployee().getDepartment().getId(), Collectors.counting()));

        List<Department> activeDepts = departmentRepository.findByActiveTrueOrderByNameAsc();
        List<DashboardDto.DepartmentStat> deptStats = activeDepts.stream()
                .map(d -> DashboardDto.DepartmentStat.builder()
                        .departmentId(d.getId())
                        .departmentCode(d.getCode())
                        .departmentName(d.getName())
                        .employeeCount(employeeRepository.countByDepartmentIdAndStatus(d.getId(), EmploymentStatus.ACTIVE))
                        .presentToday(presentByDept.getOrDefault(d.getId(), 0L))
                        .build())
                .toList();

        List<DashboardDto.AttendanceTrendPoint> trend = buildAttendanceTrend(today, null, activeEmp);

        List<DashboardDto.ActivityItem> activities = auditLogRepository
                .search(null, null, null, PageRequest.of(0, 8))
                .getContent().stream()
                .map(a -> DashboardDto.ActivityItem.builder()
                        .title(a.getAction().replace('_', ' '))
                        .subtitle(a.getDetails() != null ? a.getDetails() : a.getEntityType())
                        .category(a.getEntityType())
                        .timestamp(a.getCreatedAt().toString())
                        .build())
                .toList();

        return DashboardDto.builder()
                .role(role.name())
                .totalEmployees(totalEmp)
                .activeEmployees(activeEmp)
                .onLeaveEmployees(onLeaveEmp)
                .inactiveEmployees(inactiveEmp)
                .totalDepartments(activeDepts.size())
                .presentToday(presentToday)
                .lateToday(lateToday)
                .absentToday(absentToday)
                .pendingLeaveRequests(pendingLeaves)
                .openJobOpenings(openJobs)
                .activeApplications(activeApps)
                .unreadNotifications(unread)
                .currentMonthPayrollTotal(payrollTotal)
                .currentMonthPayrollCount(monthlyPayroll.size())
                .currentMonthPaidCount(paidCount)
                .departmentStats(deptStats)
                .attendanceTrend(trend)
                .recentActivities(activities)
                .build();
    }

    private DashboardDto buildManagerDashboard(Role role, Long userId, Long empId, LocalDate today, long unread) {
        List<Employee> team = empId != null ? employeeRepository.findTeamMembersByManagerId(empId) : List.of();
        long teamActive = team.stream().filter(e -> e.getStatus() == EmploymentStatus.ACTIVE).count();

        List<Attendance> todayAtt = empId != null
                ? attendanceRepository.findDailyAttendance(today, null, empId, null)
                : List.of();
        long presentToday = todayAtt.stream()
                .filter(a -> !a.getEmployee().getId().equals(empId)
                        && (a.getStatus() == AttendanceStatus.PRESENT
                        || a.getStatus() == AttendanceStatus.LATE
                        || a.getStatus() == AttendanceStatus.HALF_DAY))
                .count();
        long lateToday = todayAtt.stream()
                .filter(a -> !a.getEmployee().getId().equals(empId) && (a.getStatus() == AttendanceStatus.LATE || a.isLate()))
                .count();
        long pendingTeamLeaves = empId != null
                ? leaveRequestRepository.countPendingForManager(empId)
                : 0L;

        Attendance selfToday = empId != null
                ? attendanceRepository.findByEmployeeIdAndAttendanceDate(empId, today).orElse(null)
                : null;

        List<DashboardDto.AttendanceTrendPoint> trend = buildAttendanceTrend(today, empId, Math.max(1, teamActive));

        List<DashboardDto.ActivityItem> activities = notificationRepository
                .findByRecipientIdOrderByCreatedAtDesc(userId, PageRequest.of(0, 6))
                .getContent().stream()
                .map(n -> DashboardDto.ActivityItem.builder()
                        .title(n.getTitle())
                        .subtitle(n.getMessage())
                        .category(n.getType().name())
                        .timestamp(n.getCreatedAt().toString())
                        .build())
                .toList();

        return DashboardDto.builder()
                .role(role.name())
                .totalEmployees(team.size())
                .activeEmployees(teamActive)
                .presentToday(presentToday)
                .lateToday(lateToday)
                .absentToday(Math.max(0, teamActive - presentToday))
                .pendingLeaveRequests(pendingTeamLeaves)
                .unreadNotifications(unread)
                .checkedInToday(selfToday != null && selfToday.getCheckInTime() != null)
                .checkedOutToday(selfToday != null && selfToday.getCheckOutTime() != null)
                .todayCheckInTime(selfToday != null && selfToday.getCheckInTime() != null
                        ? selfToday.getCheckInTime().format(TIME_FMT) : null)
                .todayCheckOutTime(selfToday != null && selfToday.getCheckOutTime() != null
                        ? selfToday.getCheckOutTime().format(TIME_FMT) : null)
                .todayWorkingHours(selfToday != null ? selfToday.getWorkingHours() : null)
                .departmentStats(List.of())
                .attendanceTrend(trend)
                .recentActivities(activities)
                .build();
    }

    private DashboardDto buildEmployeeDashboard(Role role, Long userId, Long empId, LocalDate today, long unread) {
        Attendance selfToday = empId != null
                ? attendanceRepository.findByEmployeeIdAndAttendanceDate(empId, today).orElse(null)
                : null;

        int remainingLeave = empId != null
                ? leaveBalanceRepository.findByEmployeeIdAndYearWithDetails(empId, today.getYear()).stream()
                        .mapToInt(LeaveBalance::getRemainingDays)
                        .sum()
                : 0;

        long myPendingLeaves = empId != null
                ? leaveRequestRepository.search(LeaveStatus.PENDING, empId, null, null, null, PageRequest.of(0, 1))
                        .getTotalElements()
                : 0L;

        Payslip latestPayslip = empId != null
                ? payslipRepository.findByEmployeeIdOrderByPeriodDesc(empId).stream().findFirst().orElse(null)
                : null;

        List<DashboardDto.AttendanceTrendPoint> trend = buildAttendanceTrend(today, empId, 1L);
        List<DashboardDto.ActivityItem> activities = notificationRepository
                .findByRecipientIdOrderByCreatedAtDesc(userId, PageRequest.of(0, 6))
                .getContent().stream()
                .map(n -> DashboardDto.ActivityItem.builder()
                        .title(n.getTitle())
                        .subtitle(n.getMessage())
                        .category(n.getType().name())
                        .timestamp(n.getCreatedAt().toString())
                        .build())
                .toList();

        return DashboardDto.builder()
                .role(role.name())
                .pendingLeaveRequests(myPendingLeaves)
                .unreadNotifications(unread)
                .checkedInToday(selfToday != null && selfToday.getCheckInTime() != null)
                .checkedOutToday(selfToday != null && selfToday.getCheckOutTime() != null)
                .todayCheckInTime(selfToday != null && selfToday.getCheckInTime() != null
                        ? selfToday.getCheckInTime().format(TIME_FMT) : null)
                .todayCheckOutTime(selfToday != null && selfToday.getCheckOutTime() != null
                        ? selfToday.getCheckOutTime().format(TIME_FMT) : null)
                .todayWorkingHours(selfToday != null ? selfToday.getWorkingHours() : null)
                .totalRemainingLeaveDays(remainingLeave)
                .latestNetSalary(latestPayslip != null ? latestPayslip.getNetSalary() : null)
                .latestPayslipPeriod(latestPayslip != null
                        ? latestPayslip.getYear() + "-" + String.format("%02d", latestPayslip.getMonth()) : null)
                .departmentStats(List.of())
                .attendanceTrend(trend)
                .recentActivities(activities)
                .build();
    }

    private List<DashboardDto.AttendanceTrendPoint> buildAttendanceTrend(
            LocalDate today, Long scopeManagerOrSelfId, long headcount
    ) {
        LocalDate start = today.minusDays(6);
        List<Attendance> range = attendanceRepository.findByDateRange(start, today, null, null, scopeManagerOrSelfId);
        Map<LocalDate, List<Attendance>> byDate = range.stream()
                .collect(Collectors.groupingBy(Attendance::getAttendanceDate));

        List<DashboardDto.AttendanceTrendPoint> points = new ArrayList<>();
        for (int i = 6; i >= 0; i--) {
            LocalDate d = today.minusDays(i);
            List<Attendance> dayRecords = byDate.getOrDefault(d, List.of());
            long present = dayRecords.stream()
                    .filter(a -> a.getStatus() == AttendanceStatus.PRESENT || a.getStatus() == AttendanceStatus.HALF_DAY)
                    .count();
            long late = dayRecords.stream()
                    .filter(a -> a.getStatus() == AttendanceStatus.LATE)
                    .count();
            long absent = Math.max(0, headcount - present - late);
            points.add(DashboardDto.AttendanceTrendPoint.builder()
                    .date(d)
                    .label(d.format(LABEL_FMT))
                    .present(present)
                    .late(late)
                    .absent(absent)
                    .build());
        }
        return points;
    }
}
