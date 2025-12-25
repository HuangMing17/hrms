package com.godteam.services.auditservice.repository;

import com.godteam.services.auditservice.entity.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface AuditLogRepository extends JpaRepository<AuditLog, Long>, JpaSpecificationExecutor<AuditLog> {

       @Query("SELECT a FROM AuditLog a WHERE (a.deleted = false OR a.deleted IS NULL) AND a.id = :id")
       AuditLog findActiveById(@Param("id") Long id);

       @Query("SELECT a FROM AuditLog a WHERE (a.deleted = false OR a.deleted IS NULL) AND a.userId = :userId ORDER BY a.occurredAt DESC")
       Page<AuditLog> findByUserId(@Param("userId") Long userId, Pageable pageable);

       @Query("SELECT a FROM AuditLog a WHERE (a.deleted = false OR a.deleted IS NULL) AND a.entity = :entity AND a.entityId = :entityId ORDER BY a.occurredAt DESC")
       Page<AuditLog> findByEntity(@Param("entity") String entity,
                     @Param("entityId") Long entityId,
                     Pageable pageable);

       @Query("SELECT a FROM AuditLog a WHERE (a.deleted = false OR a.deleted IS NULL) AND " +
                     "(:action IS NULL OR a.action = :action) AND " +
                     "(:userId IS NULL OR a.userId = :userId) AND " +
                     "(:entity IS NULL OR a.entity = :entity) AND " +
                     "(:entityId IS NULL OR a.entityId = :entityId) AND " +
                     "(:from IS NULL OR a.occurredAt >= :from) AND " +
                     "(:to IS NULL OR a.occurredAt <= :to) " +
                     "ORDER BY a.occurredAt DESC")
       Page<AuditLog> search(@Param("action") String action,
                     @Param("userId") Long userId,
                     @Param("entity") String entity,
                     @Param("entityId") Long entityId,
                     @Param("from") LocalDateTime from,
                     @Param("to") LocalDateTime to,
                     Pageable pageable);

       @Query("SELECT CAST(a.occurredAt AS date) as day, COUNT(a) as count " +
                     "FROM AuditLog a WHERE (a.deleted = false OR a.deleted IS NULL) AND a.occurredAt BETWEEN :from AND :to "
                     +
                     "GROUP BY CAST(a.occurredAt AS date) ORDER BY day ASC")
       List<Object[]> countByDay(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

       @Query("SELECT a.action as action, COUNT(a) as count " +
                     "FROM AuditLog a WHERE (a.deleted = false OR a.deleted IS NULL) AND a.occurredAt BETWEEN :from AND :to "
                     +
                     "GROUP BY a.action ORDER BY count DESC")
       List<Object[]> countByAction(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);
}
