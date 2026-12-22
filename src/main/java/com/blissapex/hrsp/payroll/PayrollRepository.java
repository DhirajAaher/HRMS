package com.blissapex.hrsp.payroll;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PayrollRepository extends JpaRepository<Payroll, Long> {

    boolean existsByEmployeeIdAndYearAndMonth(Long employeeId, Integer year, Integer month);

    Optional<Payroll> findByEmployeeIdAndYearAndMonth(Long employeeId, Integer year, Integer month);

    @Query("""
            SELECT p FROM Payroll p
            JOIN FETCH p.employee e
            LEFT JOIN FETCH e.department d
            WHERE (:year IS NULL OR p.year = :year)
              AND (:month IS NULL OR p.month = :month)
              AND (:departmentId IS NULL OR d.id = :departmentId)
              AND (:status IS NULL OR p.status = :status)
              AND (:employeeId IS NULL OR e.id = :employeeId)
            ORDER BY p.year DESC, p.month DESC, e.employeeCode ASC
            """)
    List<Payroll> search(
            @Param("year") Integer year,
            @Param("month") Integer month,
            @Param("departmentId") Long departmentId,
            @Param("status") PayrollStatus status,
            @Param("employeeId") Long employeeId
    );
}
