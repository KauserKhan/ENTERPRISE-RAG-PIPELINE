package com.enterprise.rag.repository;

import com.enterprise.rag.model.DocumentChunk;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Document Chunk Repository
 */
@Repository
public interface DocumentChunkRepository extends JpaRepository<DocumentChunk, UUID> {

    List<DocumentChunk> findByDocumentIdOrderByChunkIndexAsc(UUID documentId);

    List<DocumentChunk> findByDocumentId(UUID documentId);

    Long countByDocumentId(UUID documentId);

    Long countByEmbeddingIsNotNull();

    Long countByIndexedInPineconeTrue();

    @Query("SELECT COUNT(c) FROM DocumentChunk c WHERE c.documentId = :documentId")
    Long countChunksForDocument(@Param("documentId") UUID documentId);

    @Query("SELECT c FROM DocumentChunk c WHERE c.indexedInPinecone = false")
    List<DocumentChunk> findUnindexedChunks();

    @Query("SELECT c FROM DocumentChunk c WHERE c.indexedInPinecone = false ORDER BY c.id")
    List<DocumentChunk> findUnindexedChunks(org.springframework.data.domain.Pageable pageable);

    Optional<DocumentChunk> findByPineconeId(String pineconeId);

    @Query(value = """
        SELECT c.*, 1 - (c.embedding <=> CAST(:queryVector AS vector)) AS similarity
        FROM document_chunks c
        WHERE c.embedding IS NOT NULL
        ORDER BY c.embedding <=> CAST(:queryVector AS vector)
        LIMIT :limit
        """, nativeQuery = true)
    List<DocumentChunk> findTopKByVectorSimilarity(
            @Param("queryVector") String queryVector,
            @Param("limit") int limit);

    @Query("SELECT SUM(LENGTH(c.chunkText)) FROM DocumentChunk c WHERE c.documentId = :documentId")
    Long sumChunkTextLengthByDocumentId(@Param("documentId") UUID documentId);

    void deleteByDocumentId(UUID documentId);
}