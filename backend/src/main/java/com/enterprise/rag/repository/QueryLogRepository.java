package com.enterprise.rag.repository;

import com.enterprise.rag.model.QueryLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Query Log Repository
 */
@Repository
public interface QueryLogRepository extends JpaRepository<QueryLog, UUID> {

    Page<QueryLog> findBySessionIdOrderByCreatedAtDesc(String sessionId, Pageable pageable);

    List<QueryLog> findByUserId(String userId);

    @Query("SELECT AVG(q.latencyMs) FROM QueryLog q WHERE q.createdAt >= :since")
    Double averageLatencySince(@Param("since") LocalDateTime since);

    @Query("SELECT COUNT(q) FROM QueryLog q WHERE q.createdAt >= :since")
    Long countQueriesSince(@Param("since") LocalDateTime since);

    @Query("SELECT q.searchMethod, COUNT(q) FROM QueryLog q GROUP BY q.searchMethod")
    List<Object[]> countBySearchMethod();

    @Query("SELECT q FROM QueryLog q ORDER BY q.createdAt DESC")
    Page<QueryLog> findRecentQueries(Pageable pageable);
}