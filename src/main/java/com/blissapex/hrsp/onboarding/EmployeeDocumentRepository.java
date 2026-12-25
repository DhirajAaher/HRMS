package com.blissapex.hrsp.onboarding;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface EmployeeDocumentRepository extends JpaRepository<EmployeeDocument, Long> {

    List<EmployeeDocument> findByEmployeeIdAndActiveTrueOrderByCreatedAtDesc(Long employeeId);

    long countByEmployeeIdAndActiveTrue(Long employeeId);

    long countByEmployeeIdAndActiveTrueAndVerificationStatus(Long employeeId, DocumentVerificationStatus status);

    @Query("""
            SELECT doc FROM EmployeeDocument doc
            JOIN FETCH doc.employee e
            WHERE doc.id = :id AND doc.active = true
            """)
    Optional<EmployeeDocument> findActiveByIdWithEmployee(@Param("id") Long id);

    @Query("""
            SELECT doc FROM EmployeeDocument doc
            JOIN FETCH doc.employee e
            WHERE doc.active = true
            ORDER BY doc.createdAt DESC
            """)
    List<EmployeeDocument> findAllActiveWithEmployee();
}
