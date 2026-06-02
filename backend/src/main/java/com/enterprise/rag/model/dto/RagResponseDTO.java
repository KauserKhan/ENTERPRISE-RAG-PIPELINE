package com.enterprise.rag.model.dto;

import lombok.*;
import java.util.List;
import java.util.Map;

/**
 * RAG Response DTO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RagResponseDTO {
    private String response;
    private List<SourceDocument> sources;
    private String searchMethod;
    private Integer totalChunksRetrieved;
    private Double confidence;
    private Long latencyMs;
    private String modelUsed;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class SourceDocument {
        private String chunkText;
        private String documentTitle;
        private Double score;
        private Double vectorScore;
        private Double bm25Score;
        private Integer chunkIndex;
        private Map<String, Object> metadata;
    }
}