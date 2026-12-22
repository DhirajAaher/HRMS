package com.blissapex.hrsp.leave;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface LeaveRequestRepository extends JpaRepository<LeaveRequest, Long> {

    long countByStatus(LeaveStatus status);

    @Query("""
            SELECT COUNT(lr) FROM LeaveRequest lr
            JOIN lr.employee e
            LEFT JOIN e.department d
            LEFT JOIN d.manager dm
            WHERE lr.status = com.blissapex.hrsp.leave.LeaveStatus.PENDING
              AND e.id <> :managerId
              AND (e.manager.id = :managerId OR dm.id = :managerId)
            """)
    long countPendingForManager(@Param("managerId") Long managerId);

    @Query("""
            SELECT lr FROM LeaveRequest lr
            JOIN FETCH lr.employee e
            LEFT JOIN FETCH e.department d
            LEFT JOIN FETCH d.manager
            JOIN FETCH lr.leaveType lt
            LEFT JOIN FETCH lr.approver ap
            WHERE lr.id = :id
            """)
    Optional<LeaveRequest> findByIdWithDetails(@Param("id") Long id);

    @Query("""
            SELECT COUNT(lr) > 0 FROM LeaveRequest lr
            WHERE lr.employee.id = :employeeId
              AND lr.status IN (com.blissapex.hrsp.leave.LeaveStatus.PENDING, com.blissapex.hrsp.leave.LeaveStatus.APPROVED)
              AND lr.startDate <= :endDate
              AND lr.endDate >= :startDate
            """)
    boolean existsOverlappingLeave(
            @Param("employeeId") Long employeeId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );

    @Query(value = """
            SELECT lr FROM LeaveRequest lr
            JOIN FETCH lr.employee e
            LEFT JOIN FETCH e.department d
            LEFT JOIN FETCH d.manager dm
            JOIN FETCH lr.leaveType lt
            LEFT JOIN FETCH lr.approver ap
            WHERE (:status IS NULL OR lr.status = :status)
              AND (:employeeId IS NULL OR e.id = :employeeId)
              AND (:departmentId IS NULL OR d.id = :departmentId)
              AND (:leaveTypeId IS NULL OR lt.id = :leaveTypeId)
              AND (:scopeManagerId IS NULL OR e.manager.id = :scopeManagerId OR dm.id = :scopeManagerId OR e.id = :scopeManagerId)
            ORDER BY lr.appliedAt DESC
            """,
            countQuery = """
            SELECT COUNT(lr) FROM LeaveRequest lr
            JOIN lr.employee e
            LEFT JOIN e.department d
            LEFT JOIN d.manager dm
            WHERE (:status IS NULL OR lr.status = :status)
              AND (:employeeId IS NULL OR e.id = :employeeId)
              AND (:departmentId IS NULL OR d.id = :departmentId)
              AND (:leaveTypeId IS NULL OR lr.leaveType.id = :leaveTypeId)
              AND (:scopeManagerId IS NULL OR e.manager.id = :scopeManagerId OR dm.id = :scopeManagerId OR e.id = :scopeManagerId)
            """)
    Page<LeaveRequest> search(
            @Param("status") LeaveStatus status,
            @Param("employeeId") Long employeeId,
            @Param("departmentId") Long departmentId,
            @Param("leaveTypeId") Long leaveTypeId,
            @Param("scopeManagerId") Long scopeManagerId,
            Pageable pageable
    );

    @Query("""
            SELECT lr FROM LeaveRequest lr
            JOIN FETCH lr.employee e
            JOIN FETCH lr.leaveType lt
            WHERE lr.employee.id = :employeeId
              AND lr.status = com.blissapex.hrsp.leave.LeaveStatus.APPROVED
              AND lr.startDate <= :endDate
              AND lr.endDate >= :startDate
            """)
    List<LeaveRequest> findApprovedLeavesInPeriod(
            @Param("employeeId") Long employeeId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );
}
