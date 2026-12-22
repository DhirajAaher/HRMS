package com.blissapex.hrsp.performance;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PerformanceReviewRepository extends JpaRepository<PerformanceReview, Long> {

    @Query("""
            SELECT pr FROM PerformanceReview pr
            JOIN FETCH pr.employee e
            LEFT JOIN FETCH e.department d
            LEFT JOIN FETCH d.manager
            LEFT JOIN FETCH pr.reviewer r
            WHERE pr.id = :id
            """)
    Optional<PerformanceReview> findByIdWithDetails(@Param("id") Long id);

    @Query("""
            SELECT pr FROM PerformanceReview pr
            JOIN FETCH pr.employee e
            LEFT JOIN FETCH e.department d
            LEFT JOIN FETCH d.manager dm
            LEFT JOIN FETCH pr.reviewer r
            WHERE (:employeeId IS NULL OR e.id = :employeeId)
              AND (:period IS NULL OR :period = '' OR LOWER(pr.reviewPeriod) LIKE LOWER(CONCAT('%', :period, '%')))
              AND (:status IS NULL OR pr.status = :status)
              AND (:scopeManagerId IS NULL OR e.manager.id = :scopeManagerId OR dm.id = :scopeManagerId)
            ORDER BY pr.id DESC
            """)
    List<PerformanceReview> search(
            @Param("employeeId") Long employeeId,
            @Param("period") String period,
            @Param("status") ReviewStatus status,
            @Param("scopeManagerId") Long scopeManagerId
    );
}
