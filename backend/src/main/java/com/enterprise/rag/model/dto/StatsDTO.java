package com.enterprise.rag.model.dto;

import lombok.*;
import java.util.Map;

/**
 * Pipeline Statistics DTO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StatsDTO {
    private Long totalDocuments;
    private Long totalChunks;
    private Long embeddedChunks;
    private Long indexedPinecone;
    private Long pendingDocuments;
    private Long completedDocuments;
    private Long failedDocuments;
    private Long totalQueries;
    private Long avgQueryLatencyMs;
    private Map<String, Long> documentsByStatus;
    private Map<String, Long> documentsByType;
    private Map<String, Long> storeVectorCounts;
}