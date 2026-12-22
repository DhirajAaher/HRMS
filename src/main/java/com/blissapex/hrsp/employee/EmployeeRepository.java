package com.blissapex.hrsp.employee;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface EmployeeRepository extends JpaRepository<Employee, Long> {

    Optional<Employee> findByUserId(Long userId);

    Optional<Employee> findByEmployeeCodeIgnoreCase(String employeeCode);

    Optional<Employee> findByEmailIgnoreCase(String email);

    boolean existsByEmployeeCodeIgnoreCase(String employeeCode);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByUserId(Long userId);

    List<Employee> findByManagerIdOrderByFirstNameAsc(Long managerId);

    @Query("""
            SELECT DISTINCT e FROM Employee e
            LEFT JOIN FETCH e.department d
            LEFT JOIN FETCH d.manager dm
            LEFT JOIN FETCH e.designation
            LEFT JOIN FETCH e.manager
            WHERE e.id <> :managerId
              AND (e.manager.id = :managerId OR dm.id = :managerId)
            ORDER BY e.firstName ASC
            """)
    List<Employee> findTeamMembersByManagerId(@Param("managerId") Long managerId);

    List<Employee> findByStatusOrderByFirstNameAsc(EmploymentStatus status);

    long countByStatus(EmploymentStatus status);

    long countByDepartmentId(Long departmentId);

    long countByDepartmentIdAndStatus(Long departmentId, EmploymentStatus status);

    @Query("""
            SELECT e FROM Employee e
            LEFT JOIN FETCH e.department d
            LEFT JOIN FETCH d.manager
            LEFT JOIN FETCH e.designation
            LEFT JOIN FETCH e.manager
            LEFT JOIN FETCH e.user
            WHERE e.id = :id
            """)
    Optional<Employee> findByIdWithDetails(@Param("id") Long id);

    @Query("""
            SELECT e FROM Employee e
            LEFT JOIN FETCH e.department d
            LEFT JOIN FETCH d.manager
            LEFT JOIN FETCH e.designation
            LEFT JOIN FETCH e.manager
            LEFT JOIN FETCH e.user
            WHERE e.user.id = :userId
            """)
    Optional<Employee> findByUserIdWithDetails(@Param("userId") Long userId);

    @Query(value = """
            SELECT e FROM Employee e
            LEFT JOIN FETCH e.department d
            LEFT JOIN FETCH d.manager dm
            LEFT JOIN FETCH e.designation
            LEFT JOIN FETCH e.manager
            WHERE (:q IS NULL OR :q = ''
                   OR LOWER(e.employeeCode) LIKE LOWER(CONCAT('%', :q, '%'))
                   OR LOWER(e.firstName) LIKE LOWER(CONCAT('%', :q, '%'))
                   OR LOWER(e.lastName) LIKE LOWER(CONCAT('%', :q, '%'))
                   OR LOWER(CONCAT(e.firstName, ' ', e.lastName)) LIKE LOWER(CONCAT('%', :q, '%'))
                   OR LOWER(e.email) LIKE LOWER(CONCAT('%', :q, '%')))
              AND (:departmentId IS NULL OR d.id = :departmentId)
              AND (:designationId IS NULL OR e.designation.id = :designationId)
              AND (:status IS NULL OR e.status = :status)
              AND (:managerId IS NULL OR e.manager.id = :managerId)
              AND (:scopeManagerId IS NULL OR e.manager.id = :scopeManagerId OR dm.id = :scopeManagerId OR e.id = :scopeManagerId)
            ORDER BY e.id DESC
            """,
            countQuery = """
            SELECT COUNT(e) FROM Employee e
            LEFT JOIN e.department d
            LEFT JOIN d.manager dm
            WHERE (:q IS NULL OR :q = ''
                   OR LOWER(e.employeeCode) LIKE LOWER(CONCAT('%', :q, '%'))
                   OR LOWER(e.firstName) LIKE LOWER(CONCAT('%', :q, '%'))
                   OR LOWER(e.lastName) LIKE LOWER(CONCAT('%', :q, '%'))
                   OR LOWER(CONCAT(e.firstName, ' ', e.lastName)) LIKE LOWER(CONCAT('%', :q, '%'))
                   OR LOWER(e.email) LIKE LOWER(CONCAT('%', :q, '%')))
              AND (:departmentId IS NULL OR d.id = :departmentId)
              AND (:designationId IS NULL OR e.designation.id = :designationId)
              AND (:status IS NULL OR e.status = :status)
              AND (:managerId IS NULL OR e.manager.id = :managerId)
              AND (:scopeManagerId IS NULL OR e.manager.id = :scopeManagerId OR dm.id = :scopeManagerId OR e.id = :scopeManagerId)
            """)
    Page<Employee> search(
            @Param("q") String q,
            @Param("departmentId") Long departmentId,
            @Param("designationId") Long designationId,
            @Param("status") EmploymentStatus status,
            @Param("managerId") Long managerId,
            @Param("scopeManagerId") Long scopeManagerId,
            Pageable pageable
    );
}
