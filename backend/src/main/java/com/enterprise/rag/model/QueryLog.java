package com.enterprise.rag.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Query Log Entity
 * Analytics for RAG queries and responses
 */
@Entity
@Table(name = "query_logs")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class QueryLog {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "query_text", columnDefinition = "TEXT", nullable = false)
    private String queryText;

    @Column(name = "response_text", columnDefinition = "TEXT")
    private String responseText;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private List<Map<String, Object>> sources;

    @Column(name = "model_used", length = 100)
    private String modelUsed;

    @Column(name = "latency_ms")
    private Integer latencyMs;

    @Column(name = "search_method", length = 50)
    private String searchMethod;

    @Column(name = "top_k_results")
    private Integer topKResults;

    @Column(name = "reranking_applied")
    @Builder.Default
    private Boolean rerankingApplied = false;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "user_id", length = 255)
    private String userId;

    @Column(name = "session_id", length = 255)
    private String sessionId;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private Map<String, Object> metadata;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}