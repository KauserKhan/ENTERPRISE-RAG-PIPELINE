package com.enterprise.rag.repository;

import com.enterprise.rag.model.IngestionJob;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Ingestion Job Repository
 */
@Repository
public interface IngestionJobRepository extends JpaRepository<IngestionJob, UUID> {

    List<IngestionJob> findByDocumentIdOrderByCreatedAtDesc(UUID documentId);

    List<IngestionJob> findByStatus(String status);

    @Query("SELECT j FROM IngestionJob j WHERE j.status = 'PROCESSING' ORDER BY j.createdAt ASC")
    List<IngestionJob> findActiveJobs();

    @Query("SELECT j FROM IngestionJob j WHERE j.status = 'QUEUED' ORDER BY j.createdAt ASC")
    List<IngestionJob> findQueuedJobs();

    @Query("SELECT COUNT(j) FROM IngestionJob j WHERE j.status = :status")
    Long countByStatus(@Param("status") String status);

    Optional<IngestionJob> findFirstByDocumentIdAndJobTypeOrderByCreatedAtDesc(
            UUID documentId, String jobType);
}