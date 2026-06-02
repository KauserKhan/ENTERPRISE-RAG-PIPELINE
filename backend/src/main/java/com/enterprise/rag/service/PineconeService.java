package com.enterprise.rag.service;

import com.enterprise.rag.config.PineconeConfig;
import com.enterprise.rag.model.DocumentChunk;
import io.pinecone.*;
import io.pinecone.proto.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Pinecone Service
 * Manages cloud vector database operations
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class PineconeService {

    private final PineconeClient pineconeClient;
    private final PineconeConfig pineconeConfig;
    private final EmbeddingService embeddingService;

    /**
     * Upsert a single chunk to Pinecone
     */
    public void upsertChunk(DocumentChunk chunk) {
        try {
            PineconeConnection connection = pineconeClient.getConnection(pineconeConfig.getIndexName());
            
            Vector.Builder vectorBuilder = Vector.newBuilder()
                    .setId(chunk.getId().toString())
                    .addAllValues(floatArrayToDoubleList(chunk.getEmbedding()))
                    .setMetadata(MetadataMap.newBuilder()
                            .putFields("documentId", Value.newBuilder()
                                    .setTextValue(chunk.getDocumentId().toString()).build())
                            .putFields("chunkIndex", Value.newBuilder()
                                    .setIntValue(chunk.getChunkIndex()).build())
                            .putFields("text", Value.newBuilder()
                                    .setTextValue(chunk.getChunkText()).build())
                            .build());

            UpsertRequest upsertRequest = UpsertRequest.newBuilder()
                    .setVectors(vectorBuilder.build())
                    .setNamespace("default")
                    .build();

            connection.getIndex().upsert(upsertRequest);
            log.debug("Upserted chunk {} to Pinecone", chunk.getId());
            
        } catch (Exception e) {
            log.error("Failed to upsert chunk to Pinecone: {}", e.getMessage());
            throw new RuntimeException("Pinecone upsert failed", e);
        }
    }

    /**
     * Upsert multiple chunks in batch
     */
    public void upsertChunks(List<DocumentChunk> chunks) {
        if (chunks.isEmpty()) return;

        try {
            PineconeConnection connection = pineconeClient.getConnection(pineconeConfig.getIndexName());
            
            List<Vector> vectors = chunks.stream()
                    .map(chunk -> Vector.newBuilder()
                            .setId(chunk.getId().toString())
                            .addAllValues(floatArrayToDoubleList(chunk.getEmbedding()))
                            .setMetadata(MetadataMap.newBuilder()
                                    .putFields("documentId", Value.newBuilder()
                                            .setTextValue(chunk.getDocumentId().toString()).build())
                                    .putFields("chunkIndex", Value.newBuilder()
                                            .setIntValue(chunk.getChunkIndex()).build())
                                    .putFields("text", Value.newBuilder()
                                            .setTextValue(chunk.getChunkText()).build())
                                    .build())
                            .build())
                    .collect(Collectors.toList());

            UpsertRequest upsertRequest = UpsertRequest.newBuilder()
                    .addAllVectors(vectors)
                    .setNamespace("default")
                    .build();

            connection.getIndex().upsert(upsertRequest);
            log.info("Upserted {} chunks to Pinecone", chunks.size());
            
        } catch (Exception e) {
            log.error("Failed to upsert chunks batch to Pinecone: {}", e.getMessage());
            throw new RuntimeException("Pinecone batch upsert failed", e);
        }
    }

    /**
     * Query Pinecone for similar vectors
     */
    public List<PineconeQueryResult> query(float[] queryVector, int topK) {
        return query(queryVector, topK, null);
    }

    /**
     * Query Pinecone with filter
     */
    public List<PineconeQueryResult> query(float[] queryVector, int topK, Map<String, String> filter) {
        try {
            PineconeConnection connection = pineconeClient.getConnection(pineconeConfig.getIndexName());

            QueryRequest.Builder queryBuilder = QueryRequest.newBuilder()
                    .addAllVector(floatArrayToDoubleList(queryVector))
                    .setTopK(topK)
                    .setNamespace("default")
                    .setIncludeMetadata(true);

            if (filter != null && !filter.isEmpty()) {
                SparseValues.Builder sparseBuilder = SparseValues.newBuilder();
                for (Map.Entry<String, String> entry : filter.entrySet()) {
                    sparseBuilder.addIndices(entry.getKey());
                    sparseBuilder.addValues(Double.parseDouble(entry.getValue()));
                }
            }

            QueryRequest queryRequest = queryBuilder.build();
            QueryResponse response = connection.getIndex().query(queryRequest);

            return response.getMatchesList().stream()
                    .map(match -> new PineconeQueryResult(
                            match.getId(),
                            match.getScore(),
                            parseMetadata(match.getMetadata())
                    ))
                    .collect(Collectors.toList());

        } catch (Exception e) {
            log.error("Pinecone query failed: {}", e.getMessage());
            throw new RuntimeException("Pinecone query failed", e);
        }
    }

    /**
     * Delete vectors by document ID
     */
    public void deleteByDocumentId(UUID documentId) {
        try {
            PineconeConnection connection = pineconeClient.getConnection(pineconeConfig.getIndexName());

            DeleteRequest deleteRequest = DeleteRequest.newBuilder()
                    .setFilter(MetadataMap.newBuilder()
                            .putFields("documentId", Value.newBuilder()
                                    .setTextValue(documentId.toString()).build())
                            .build())
                    .setNamespace("default")
                    .build();

            connection.getIndex().delete(deleteRequest);
            log.info("Deleted vectors for document {} from Pinecone", documentId);
            
        } catch (Exception e) {
            log.error("Failed to delete from Pinecone: {}", e.getMessage());
        }
    }

    /**
     * Get index stats
     */
    public PineconeIndexStats getIndexStats() {
        try {
            PineconeConnection connection = pineconeClient.getConnection(pineconeConfig.getIndexName());
            DescribeIndexStatsResponse stats = connection.getIndex().describeIndexStats();
            
            return new PineconeIndexStats(
                    stats.getTotalRecordCount(),
                    stats.getDimension(),
                    stats.getIndexFullness()
            );
            
        } catch (Exception e) {
            log.error("Failed to get Pinecone stats: {}", e.getMessage());
            return new PineconeIndexStats(0, 0, 0.0);
        }
    }

    private List<Double> floatArrayToDoubleList(float[] arr) {
        List<Double> result = new ArrayList<>(arr.length);
        for (float v : arr) {
            result.add((double) v);
        }
        return result;
    }

    private Map<String, Object> parseMetadata(MetadataMap metadata) {
        if (metadata == null) return Collections.emptyMap();
        
        Map<String, Object> result = new HashMap<>();
        metadata.getFieldsMap().forEach((key, value) -> {
            if (value.hasTextValue()) {
                result.put(key, value.getTextValue());
            } else if (value.hasIntValue()) {
                result.put(key, value.getIntValue());
            } else if (value.hasDoubleValue()) {
                result.put(key, value.getDoubleValue());
            }
        });
        return result;
    }

    public record PineconeQueryResult(String id, double score, Map<String, Object> metadata) {}
    
    public record PineconeIndexStats(long totalVectors, int dimension, double fullness) {}
}