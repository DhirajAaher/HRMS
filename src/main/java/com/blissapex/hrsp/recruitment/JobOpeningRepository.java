package com.blissapex.hrsp.recruitment;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface JobOpeningRepository extends JpaRepository<JobOpening, Long> {

    boolean existsByJobCodeIgnoreCase(String jobCode);

    long countByStatus(JobStatus status);

    @Query("""
            SELECT j FROM JobOpening j
            LEFT JOIN FETCH j.department d
            LEFT JOIN FETCH j.designation des
            WHERE (:status IS NULL OR j.status = :status)
              AND (:departmentId IS NULL OR d.id = :departmentId)
              AND (:q IS NULL OR :q = ''
                   OR LOWER(j.title) LIKE LOWER(CONCAT('%', :q, '%'))
                   OR LOWER(j.jobCode) LIKE LOWER(CONCAT('%', :q, '%')))
            ORDER BY j.id DESC
            """)
    List<JobOpening> search(
            @Param("status") JobStatus status,
            @Param("departmentId") Long departmentId,
            @Param("q") String q
    );
}
