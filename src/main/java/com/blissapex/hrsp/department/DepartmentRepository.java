package com.blissapex.hrsp.department;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface DepartmentRepository extends JpaRepository<Department, Long> {

    Optional<Department> findByCodeIgnoreCase(String code);

    Optional<Department> findByNameIgnoreCase(String name);

    boolean existsByCodeIgnoreCase(String code);

    boolean existsByNameIgnoreCase(String name);

    List<Department> findByActiveTrueOrderByNameAsc();

    @Query("""
            SELECT d FROM Department d
            LEFT JOIN FETCH d.manager
            WHERE (:q IS NULL OR :q = ''
                   OR LOWER(d.name) LIKE LOWER(CONCAT('%', :q, '%'))
                   OR LOWER(d.code) LIKE LOWER(CONCAT('%', :q, '%')))
              AND (:active IS NULL OR d.active = :active)
            ORDER BY d.name ASC
            """)
    List<Department> search(@Param("q") String q, @Param("active") Boolean active);
}
