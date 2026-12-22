package com.blissapex.hrsp.dashboard;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DashboardDto {
    private String role;
    private long totalEmployees;
    private long activeEmployees;
    private long onLeaveEmployees;
    private long inactiveEmployees;
    private long totalDepartments;

    private long presentToday;
    private long lateToday;
    private long absentToday;

    private long pendingLeaveRequests;
    private long openJobOpenings;
    private long activeApplications;
    private long unreadNotifications;

    private BigDecimal currentMonthPayrollTotal;
    private long currentMonthPayrollCount;
    private long currentMonthPaidCount;

    // Employee self-service quick summary
    private boolean checkedInToday;
    private boolean checkedOutToday;
    private String todayCheckInTime;
    private String todayCheckOutTime;
    private BigDecimal todayWorkingHours;
    private int totalRemainingLeaveDays;
    private BigDecimal latestNetSalary;
    private String latestPayslipPeriod;

    private List<DepartmentStat> departmentStats;
    private List<AttendanceTrendPoint> attendanceTrend;
    private List<ActivityItem> recentActivities;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DepartmentStat {
        private Long departmentId;
        private String departmentCode;
        private String departmentName;
        private long employeeCount;
        private long presentToday;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AttendanceTrendPoint {
        private LocalDate date;
        private String label;
        private long present;
        private long late;
        private long absent;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ActivityItem {
        private String title;
        private String subtitle;
        private String category;
        private String timestamp;
    }
}
