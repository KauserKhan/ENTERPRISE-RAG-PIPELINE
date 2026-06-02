package com.enterprise.rag.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

/**
 * Document Chunk Entity
 * Represents a chunk of text with its vector embedding
 */
@Entity
@Table(name = "document_chunks", 
       uniqueConstraints = @UniqueConstraint(columnNames = {"document_id", "chunk_index"}))
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DocumentChunk {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "document_id", nullable = false)
    private UUID documentId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "document_id", insertable = false, updatable = false)
    private Document document;

    @Column(name = "chunk_text", columnDefinition = "TEXT", nullable = false)
    private String chunkText;

    @Column(name = "chunk_index", nullable = false)
    private Integer chunkIndex;

    @Column(name = "start_position")
    private Integer startPosition;

    @Column(name = "end_position")
    private Integer endPosition;

    @Column(columnDefinition = "vector(1536)")
    private float[] embedding;

    @Column(name = "embedding_model", length = 100)
    private String embeddingModel;

    @Column(name = "bm25_score")
    private Float bm25Score;

    @Column(name = "combined_score")
    private Float combinedScore;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private Map<String, Object> metadata;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "indexed_in_pinecone")
    @Builder.Default
    private Boolean indexedInPinecone = false;

    @Column(name = "pinecone_id", length = 255)
    private String pineconeId;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}