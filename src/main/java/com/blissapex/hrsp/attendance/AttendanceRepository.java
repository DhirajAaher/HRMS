package com.blissapex.hrsp.attendance;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface AttendanceRepository extends JpaRepository<Attendance, Long> {

    Optional<Attendance> findByEmployeeIdAndAttendanceDate(Long employeeId, LocalDate attendanceDate);

    boolean existsByEmployeeIdAndAttendanceDate(Long employeeId, LocalDate attendanceDate);

    long countByAttendanceDateAndStatusIn(LocalDate attendanceDate, List<AttendanceStatus> statuses);

    @Query("""
            SELECT a FROM Attendance a
            JOIN FETCH a.employee e
            LEFT JOIN FETCH e.department d
            LEFT JOIN FETCH d.manager dm
            WHERE a.attendanceDate = :date
              AND (:departmentId IS NULL OR d.id = :departmentId)
              AND (:scopeManagerId IS NULL OR e.manager.id = :scopeManagerId OR dm.id = :scopeManagerId OR e.id = :scopeManagerId)
              AND (:selfEmployeeId IS NULL OR e.id = :selfEmployeeId)
            ORDER BY e.employeeCode ASC
            """)
    List<Attendance> findDailyAttendance(
            @Param("date") LocalDate date,
            @Param("departmentId") Long departmentId,
            @Param("scopeManagerId") Long scopeManagerId,
            @Param("selfEmployeeId") Long selfEmployeeId
    );

    @Query("""
            SELECT a FROM Attendance a
            JOIN FETCH a.employee e
            LEFT JOIN FETCH e.department d
            LEFT JOIN FETCH d.manager dm
            WHERE a.attendanceDate BETWEEN :startDate AND :endDate
              AND (:employeeId IS NULL OR e.id = :employeeId)
              AND (:departmentId IS NULL OR d.id = :departmentId)
              AND (:scopeManagerId IS NULL OR e.manager.id = :scopeManagerId OR dm.id = :scopeManagerId OR e.id = :scopeManagerId)
            ORDER BY a.attendanceDate DESC, e.employeeCode ASC
            """)
    List<Attendance> findByDateRange(
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate,
            @Param("employeeId") Long employeeId,
            @Param("departmentId") Long departmentId,
            @Param("scopeManagerId") Long scopeManagerId
    );

    List<Attendance> findByEmployeeIdAndAttendanceDateBetweenOrderByAttendanceDateDesc(
            Long employeeId, LocalDate startDate, LocalDate endDate
    );
}
