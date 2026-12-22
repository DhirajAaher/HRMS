package com.blissapex.hrsp.payroll;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface SalaryStructureRepository extends JpaRepository<SalaryStructure, Long> {

    @Query("""
            SELECT s FROM SalaryStructure s
            JOIN FETCH s.employee e
            LEFT JOIN FETCH e.department
            LEFT JOIN FETCH e.designation
            WHERE e.id = :employeeId
            """)
    Optional<SalaryStructure> findByEmployeeIdWithDetails(@Param("employeeId") Long employeeId);

    Optional<SalaryStructure> findByEmployeeId(Long employeeId);

    @Query("""
            SELECT s FROM SalaryStructure s
            JOIN FETCH s.employee e
            LEFT JOIN FETCH e.department
            LEFT JOIN FETCH e.designation
            ORDER BY e.employeeCode ASC
            """)
    List<SalaryStructure> findAllWithDetails();

    @Query("""
            SELECT s FROM SalaryStructure s
            JOIN FETCH s.employee e
            WHERE s.active = true AND e.status = com.blissapex.hrsp.employee.EmploymentStatus.ACTIVE
            """)
    List<SalaryStructure> findAllActiveEmployeeStructures();
}
