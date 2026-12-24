package IFFPO_Web_Platform.repository;

import IFFPO_Web_Platform.entity.AuditEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;

public interface AuditEventRepository extends JpaRepository<AuditEvent, Long> {
    @Query("""
        SELECT e FROM AuditEvent e
        WHERE (:search = ''
          OR LOWER(e.actorName) LIKE LOWER(CONCAT('%', :search, '%'))
          OR LOWER(e.actorEmail) LIKE LOWER(CONCAT('%', :search, '%'))
          OR LOWER(e.actionLabel) LIKE LOWER(CONCAT('%', :search, '%'))
          OR LOWER(COALESCE(e.targetLabel, '')) LIKE LOWER(CONCAT('%', :search, '%')))
          AND (:actionType = '' OR e.actionType = :actionType)
          AND e.createdAt >= :startAt
          AND e.createdAt <= :endAt
          AND e.createdAt >= :retentionCutoff
        ORDER BY e.createdAt DESC
        """)
    Page<AuditEvent> search(@Param("search") String search,
                            @Param("actionType") String actionType,
                            @Param("startAt") LocalDateTime startAt,
                            @Param("endAt") LocalDateTime endAt,
                            @Param("retentionCutoff") LocalDateTime retentionCutoff,
                            Pageable pageable);

    long countDistinctByActorEmailIsNotNull();

    @Modifying
    @Query("DELETE FROM AuditEvent e WHERE e.createdAt < :cutoff")
    int deleteOlderThan(@Param("cutoff") LocalDateTime cutoff);

    @Query("SELECT COUNT(DISTINCT e.actorEmail) FROM AuditEvent e")
    long countDistinctActors();

    @Query("SELECT MAX(e.createdAt) FROM AuditEvent e")
    LocalDateTime findLatestEventAt();
}