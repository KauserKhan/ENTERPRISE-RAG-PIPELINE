package com.enterprise.rag.model.dto;

import lombok.*;
import java.util.List;
import java.util.Map;

/**
 * RAG Query Request DTO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RagQueryDTO {
    private String query;
    private String sessionId;
    private String userId;
    private Integer topK;
    private Double vectorWeight;
    private Double bm25Weight;
    private Boolean enableReranking;
    private Boolean usePinecone;
    private List<String> documentIds;
    private Map<String, Object> metadata;
}