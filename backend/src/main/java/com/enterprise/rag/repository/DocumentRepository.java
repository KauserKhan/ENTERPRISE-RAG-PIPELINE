package com.enterprise.rag.repository;

import com.enterprise.rag.model.Document;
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
 * Document Repository
 */
@Repository
public interface DocumentRepository extends JpaRepository<Document, UUID> {

    Page<Document> findByIngestionStatus(String status, Pageable pageable);

    List<Document> findByIngestionStatusIn(List<String> statuses);

    @Query("SELECT d FROM Document d WHERE d.ingestionStatus = :status")
    List<Document> findAllByStatus(@Param("status") String status);

    @Query("SELECT COUNT(d) FROM Document d WHERE d.ingestionStatus = :status")
    Long countByStatus(@Param("status") String status);

    @Query("SELECT d FROM Document d WHERE d.title LIKE %:keyword% OR d.content LIKE %:keyword%")
    Page<Document> searchByKeyword(@Param("keyword") String keyword, Pageable pageable);

    @Query("SELECT d FROM Document d WHERE d.createdAt BETWEEN :start AND :end")
    List<Document> findByDateRange(
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end);

    @Query("SELECT d.fileType, COUNT(d) FROM Document d GROUP BY d.fileType")
    List<Object[]> countByFileType();

    @Query("SELECT d.ingestionStatus, COUNT(d) FROM Document d GROUP BY d.ingestionStatus")
    List<Object[]> countByIngestionStatus();

    boolean existsByChecksum(String checksum);
}