package com.blissapex.hrsp.recruitment;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ApplicationRepository extends JpaRepository<Application, Long> {

    boolean existsByJobOpeningIdAndCandidateId(Long jobOpeningId, Long candidateId);

    long countByJobOpeningId(Long jobOpeningId);

    long countByStatusNotIn(List<ApplicationStatus> statuses);

    @Query("""
            SELECT a FROM Application a
            JOIN FETCH a.jobOpening j
            LEFT JOIN FETCH j.department
            JOIN FETCH a.candidate c
            WHERE (:jobOpeningId IS NULL OR j.id = :jobOpeningId)
              AND (:status IS NULL OR a.status = :status)
              AND (:q IS NULL OR :q = ''
                   OR LOWER(c.fullName) LIKE LOWER(CONCAT('%', :q, '%'))
                   OR LOWER(j.title) LIKE LOWER(CONCAT('%', :q, '%')))
            ORDER BY a.appliedAt DESC
            """)
    List<Application> search(
            @Param("jobOpeningId") Long jobOpeningId,
            @Param("status") ApplicationStatus status,
            @Param("q") String q
    );
}
