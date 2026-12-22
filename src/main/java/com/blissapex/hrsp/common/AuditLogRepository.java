package com.blissapex.hrsp.common;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

    @Query("""
            SELECT a FROM AuditLog a
            WHERE (:entityType IS NULL OR :entityType = '' OR LOWER(a.entityType) = LOWER(:entityType))
              AND (:action IS NULL OR :action = '' OR LOWER(a.action) LIKE LOWER(CONCAT('%', :action, '%')))
              AND (:actor IS NULL OR :actor = '' OR LOWER(a.actorUsername) LIKE LOWER(CONCAT('%', :actor, '%')))
            ORDER BY a.createdAt DESC
            """)
    Page<AuditLog> search(
            @Param("entityType") String entityType,
            @Param("action") String action,
            @Param("actor") String actor,
            Pageable pageable
    );
}
