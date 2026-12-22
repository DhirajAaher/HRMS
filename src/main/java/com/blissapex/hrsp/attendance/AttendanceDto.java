package com.blissapex.hrsp.attendance;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AttendanceDto {
    private Long id;
    private Long employeeId;
    private String employeeCode;
    private String employeeName;
    private String departmentName;
    private LocalDate attendanceDate;
    private LocalTime checkInTime;
    private LocalTime checkOutTime;
    private BigDecimal workingHours;
    private boolean late;
    private Integer lateMinutes;
    private AttendanceStatus status;
    private String remarks;

    public static AttendanceDto from(Attendance a) {
        return AttendanceDto.builder()
                .id(a.getId())
                .employeeId(a.getEmployee().getId())
                .employeeCode(a.getEmployee().getEmployeeCode())
                .employeeName(a.getEmployee().getFullName())
                .departmentName(a.getEmployee().getDepartment() != null ? a.getEmployee().getDepartment().getName() : null)
                .attendanceDate(a.getAttendanceDate())
                .checkInTime(a.getCheckInTime())
                .checkOutTime(a.getCheckOutTime())
                .workingHours(a.getWorkingHours())
                .late(a.isLate())
                .lateMinutes(a.getLateMinutes())
                .status(a.getStatus())
                .remarks(a.getRemarks())
                .build();
    }
}
