package com.blissapex.hrsp.designation;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface DesignationRepository extends JpaRepository<Designation, Long> {

    Optional<Designation> findByCodeIgnoreCase(String code);

    Optional<Designation> findByTitleIgnoreCase(String title);

    boolean existsByCodeIgnoreCase(String code);

    boolean existsByTitleIgnoreCase(String title);

    List<Designation> findByActiveTrueOrderByTitleAsc();

    @Query("""
            SELECT d FROM Designation d
            LEFT JOIN FETCH d.department
            WHERE (:q IS NULL OR :q = ''
                   OR LOWER(d.title) LIKE LOWER(CONCAT('%', :q, '%'))
                   OR LOWER(d.code) LIKE LOWER(CONCAT('%', :q, '%'))
                   OR LOWER(COALESCE(d.level, '')) LIKE LOWER(CONCAT('%', :q, '%')))
              AND (:departmentId IS NULL OR d.department.id = :departmentId)
              AND (:active IS NULL OR d.active = :active)
            ORDER BY d.title ASC
            """)
    List<Designation> search(
            @Param("q") String q,
            @Param("departmentId") Long departmentId,
            @Param("active") Boolean active
    );
}
