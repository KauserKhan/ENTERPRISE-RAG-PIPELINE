package com.enterprise.rag.service;

import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.embedding.EmbeddingRequest;
import org.springframework.ai.embedding.EmbeddingResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

/**
 * Embedding Service
 * Handles text embedding generation using OpenAI
 */
@Service
public class EmbeddingService {

    private final EmbeddingModel embeddingModel;
    private final Executor embeddingExecutor;

    @Value("${spring.ai.openai.embedding.model:text-embedding-3}")
    private String embeddingModelName;

    @Value("${spring.ai.openai.embedding.dimensions:1536}")
    private int embeddingDimensions;

    public EmbeddingService(EmbeddingModel embeddingModel,
                           Executor embeddingExecutor) {
        this.embeddingModel = embeddingModel;
        this.embeddingExecutor = embeddingExecutor;
    }

    /**
     * Generate embedding for a single text
     */
    public float[] generateEmbedding(String text) {
        EmbeddingRequest request = EmbeddingRequest.builder()
                .model(embeddingModelName)
                .value(text)
                .build();
        
        EmbeddingResponse response = embeddingModel.call(request);
        
        if (response.getResults() != null && !response.getResults().isEmpty()) {
            return response.getResults().get(0).getEmbedding();
        }
        
        throw new RuntimeException("Failed to generate embedding");
    }

    /**
     * Generate embeddings for multiple texts (batch)
     */
    public List<float[]> generateEmbeddings(List<String> texts) {
        EmbeddingRequest request = EmbeddingRequest.builder()
                .model(embeddingModelName)
                .values(texts)
                .build();
        
        EmbeddingResponse response = embeddingModel.call(request);
        
        return response.getResults().stream()
                .map(r -> r.getEmbedding())
                .toList();
    }

    /**
     * Generate embedding asynchronously
     */
    public CompletableFuture<float[]> generateEmbeddingAsync(String text) {
        return CompletableFuture.supplyAsync(() -> generateEmbedding(text), embeddingExecutor);
    }

    /**
     * Generate embeddings asynchronously for multiple texts
     */
    public CompletableFuture<List<float[]>> generateEmbeddingsAsync(List<String> texts) {
        return CompletableFuture.supplyAsync(() -> generateEmbeddings(texts), embeddingExecutor);
    }

    /**
     * Calculate cosine similarity between two vectors
     */
    public float cosineSimilarity(float[] vec1, float[] vec2) {
        if (vec1.length != vec2.length) {
            throw new IllegalArgumentException("Vector dimensions must match");
        }
        
        float dotProduct = 0;
        float magnitude1 = 0;
        float magnitude2 = 0;
        
        for (int i = 0; i < vec1.length; i++) {
            dotProduct += vec1[i] * vec2[i];
            magnitude1 += vec1[i] * vec1[i];
            magnitude2 += vec2[i] * vec2[i];
        }
        
        magnitude1 = (float) Math.sqrt(magnitude1);
        magnitude2 = (float) Math.sqrt(magnitude2);
        
        if (magnitude1 == 0 || magnitude2 == 0) {
            return 0;
        }
        
        return dotProduct / (magnitude1 * magnitude2);
    }

    public String getModelName() {
        return embeddingModelName;
    }

    public int getDimensions() {
        return embeddingDimensions;
    }
}