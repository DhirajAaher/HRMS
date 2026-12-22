package com.blissapex.hrsp.payroll;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PayslipRepository extends JpaRepository<Payslip, Long> {

    Optional<Payslip> findByPayrollId(Long payrollId);

    @Query("""
            SELECT ps FROM Payslip ps
            JOIN FETCH ps.employee e
            LEFT JOIN FETCH e.department
            LEFT JOIN FETCH e.designation
            WHERE ps.id = :id
            """)
    Optional<Payslip> findByIdWithDetails(@Param("id") Long id);

    @Query("""
            SELECT ps FROM Payslip ps
            JOIN FETCH ps.employee e
            LEFT JOIN FETCH e.department
            LEFT JOIN FETCH e.designation
            WHERE e.id = :employeeId
            ORDER BY ps.year DESC, ps.month DESC
            """)
    List<Payslip> findByEmployeeIdOrderByPeriodDesc(@Param("employeeId") Long employeeId);
}
