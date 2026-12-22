package com.blissapex.hrsp.leave;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface LeaveBalanceRepository extends JpaRepository<LeaveBalance, Long> {

    @Query("""
            SELECT lb FROM LeaveBalance lb
            JOIN FETCH lb.leaveType lt
            JOIN FETCH lb.employee e
            WHERE e.id = :employeeId AND lb.year = :year
            ORDER BY lt.name ASC
            """)
    List<LeaveBalance> findByEmployeeIdAndYearWithDetails(
            @Param("employeeId") Long employeeId,
            @Param("year") Integer year
    );

    Optional<LeaveBalance> findByEmployeeIdAndLeaveTypeIdAndYear(Long employeeId, Long leaveTypeId, Integer year);
}
