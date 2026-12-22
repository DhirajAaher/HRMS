package com.blissapex.hrsp.recruitment;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CandidateRepository extends JpaRepository<Candidate, Long> {

    Optional<Candidate> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    @Query("""
            SELECT c FROM Candidate c
            WHERE (:q IS NULL OR :q = ''
                   OR LOWER(c.fullName) LIKE LOWER(CONCAT('%', :q, '%'))
                   OR LOWER(c.email) LIKE LOWER(CONCAT('%', :q, '%'))
                   OR LOWER(COALESCE(c.skills, '')) LIKE LOWER(CONCAT('%', :q, '%')))
            ORDER BY c.id DESC
            """)
    List<Candidate> search(@Param("q") String q);
}
