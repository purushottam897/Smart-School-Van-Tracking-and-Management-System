package com.schoolvan.tracking.repository;

import com.schoolvan.tracking.entity.AuditLog;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {
    @Query("SELECT a FROM AuditLog a LEFT JOIN FETCH a.actorUser ORDER BY a.createdAt DESC")
    List<AuditLog> findRecentWithActor();
}
