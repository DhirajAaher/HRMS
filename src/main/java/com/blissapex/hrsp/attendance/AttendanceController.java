package com.blissapex.hrsp.attendance;

import com.blissapex.hrsp.common.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/attendance")
@RequiredArgsConstructor
public class AttendanceController {

    private final AttendanceService attendanceService;

    @PostMapping("/check-in")
    public ResponseEntity<ApiResponse<AttendanceDto>> checkIn(
            @Valid @RequestBody(required = false) CheckInRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Checked in successfully", attendanceService.checkIn(request)));
    }

    @PostMapping("/check-out")
    public ResponseEntity<ApiResponse<AttendanceDto>> checkOut(
            @Valid @RequestBody(required = false) CheckOutRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Checked out successfully", attendanceService.checkOut(request)));
    }

    @GetMapping("/today/me")
    public ResponseEntity<ApiResponse<AttendanceDto>> getMyToday() {
        return ResponseEntity.ok(ApiResponse.ok(attendanceService.getMyTodayAttendance()));
    }

    @GetMapping("/daily")
    public ResponseEntity<ApiResponse<List<AttendanceDto>>> getDailyAttendance(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) Long departmentId) {
        return ResponseEntity.ok(ApiResponse.ok(attendanceService.getDailyAttendance(date, departmentId)));
    }

    @GetMapping("/monthly")
    public ResponseEntity<ApiResponse<List<AttendanceDto>>> getMonthlyAttendance(
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) Integer month,
            @RequestParam(required = false) Long employeeId,
            @RequestParam(required = false) Long departmentId) {
        LocalDate now = LocalDate.now();
        int targetYear = year != null ? year : now.getYear();
        int targetMonth = month != null ? month : now.getMonthValue();
        return ResponseEntity.ok(ApiResponse.ok(
                attendanceService.getMonthlyAttendance(targetYear, targetMonth, employeeId, departmentId)));
    }

    @GetMapping("/summary")
    public ResponseEntity<ApiResponse<AttendanceSummaryDto>> getSummary(
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) Integer month,
            @RequestParam(required = false) Long employeeId,
            @RequestParam(required = false) Long departmentId) {
        LocalDate now = LocalDate.now();
        int targetYear = year != null ? year : now.getYear();
        int targetMonth = month != null ? month : now.getMonthValue();
        return ResponseEntity.ok(ApiResponse.ok(
                attendanceService.getMonthlySummary(targetYear, targetMonth, employeeId, departmentId)));
    }

    @PostMapping("/manual")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public ResponseEntity<ApiResponse<AttendanceDto>> recordManual(
            @Valid @RequestBody AttendanceManualRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Attendance record saved",
                attendanceService.recordManualAttendance(request)));
    }
}