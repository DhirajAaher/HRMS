package com.blissapex.hrsp.onboarding;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface OnboardingProfileRepository extends JpaRepository<OnboardingProfile, Long> {

    Optional<OnboardingProfile> findByEmployeeId(Long employeeId);

    @Query("""
            SELECT op FROM OnboardingProfile op
            JOIN FETCH op.employee e
            LEFT JOIN FETCH e.department d
            LEFT JOIN FETCH e.designation des
            WHERE e.id = :employeeId
            """)
    Optional<OnboardingProfile> findByEmployeeIdWithDetails(@Param("employeeId") Long employeeId);

    @Query("""
            SELECT op FROM OnboardingProfile op
            JOIN FETCH op.employee e
            LEFT JOIN FETCH e.department d
            LEFT JOIN FETCH e.designation des
            """)
    List<OnboardingProfile> findAllWithEmployeeDetails();
}
