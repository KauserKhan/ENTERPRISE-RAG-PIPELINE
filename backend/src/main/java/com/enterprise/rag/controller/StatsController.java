package com.enterprise.rag.controller;

import com.enterprise.rag.model.dto.StatsDTO;
import com.enterprise.rag.repository.*;
import com.enterprise.rag.service.PineconeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Statistics Controller
 * Provides pipeline statistics and health metrics
 */
@RestController
@RequestMapping("/stats")
@RequiredArgsConstructor
@Slf4j
public class StatsController {

    private final DocumentRepository documentRepository;
    private final DocumentChunkRepository chunkRepository;
    private final QueryLogRepository queryLogRepository;
    private final PineconeService pineconeService;

    /**
     * Get comprehensive pipeline statistics
     */
    @GetMapping
    public ResponseEntity<StatsDTO> getStats() {
        long totalDocuments = documentRepository.count();
        long totalChunks = chunkRepository.count();
        long embeddedChunks = chunkRepository.countByEmbeddingIsNotNull();
        long indexedPinecone = chunkRepository.countByIndexedInPineconeTrue();

        // Document status counts
        Long pending = documentRepository.countByStatus("PENDING");
        Long completed = documentRepository.countByStatus("COMPLETED");
        Long failed = documentRepository.countByStatus("FAILED");

        // Query statistics
        Long totalQueries = queryLogRepository.count();
        Double avgLatency = queryLogRepository.averageLatencySince(
                java.time.LocalDateTime.now().minusDays(7));

        // Documents by status
        List<Object[]> statusCounts = documentRepository.countByIngestionStatus();
        Map<String, Long> documentsByStatus = new HashMap<>();
        for (Object[] row : statusCounts) {
            documentsByStatus.put((String) row[0], (Long) row[1]);
        }

        // Documents by type
        List<Object[]> typeCounts = documentRepository.countByFileType();
        Map<String, Long> documentsByType = new HashMap<>();
        for (Object[] row : typeCounts) {
            documentsByType.put((String) row[0], (Long) row[1]);
        }

        // Pinecone stats
        PineconeService.PineconeIndexStats pineconeStats = pineconeService.getIndexStats();
        Map<String, Long> storeVectorCounts = Map.of(
                "postgresql", embeddedChunks,
                "pinecone", pineconeStats.totalVectors()
        );

        StatsDTO stats = StatsDTO.builder()
                .totalDocuments(totalDocuments)
                .totalChunks(totalChunks)
                .embeddedChunks(embeddedChunks)
                .indexedPinecone(indexedPinecone)
                .pendingDocuments(pending != null ? pending : 0)
                .completedDocuments(completed != null ? completed : 0)
                .failedDocuments(failed != null ? failed : 0)
                .totalQueries(totalQueries)
                .avgQueryLatencyMs(avgLatency != null ? avgLatency.longValue() : 0)
                .documentsByStatus(documentsByStatus)
                .documentsByType(documentsByType)
                .storeVectorCounts(storeVectorCounts)
                .build();

        return ResponseEntity.ok(stats);
    }

    /**
     * Health check endpoint
     */
    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> healthCheck() {
        Map<String, Object> health = new HashMap<>();
        
        boolean dbHealthy = true;
        boolean pineconeHealthy = true;

        try {
            documentRepository.count();
        } catch (Exception e) {
            dbHealthy = false;
            health.put("dbError", e.getMessage());
        }

        try {
            pineconeService.getIndexStats();
        } catch (Exception e) {
            pineconeHealthy = false;
            health.put("pineconeError", e.getMessage());
        }

        health.put("status", dbHealthy && pineconeHealthy ? "UP" : "DEGRADED");
        health.put("database", dbHealthy ? "UP" : "DOWN");
        health.put("pinecone", pineconeHealthy ? "UP" : "DOWN");
        health.put("timestamp", java.time.LocalDateTime.now());

        return ResponseEntity.ok(health);
    }
}