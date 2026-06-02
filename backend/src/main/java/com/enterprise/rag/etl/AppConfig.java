package com.enterprise.rag.etl;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Application Configuration Component
 */
@Component
public class AppConfig {

    @Value("${app.sync.batch-size:100}")
    private int batchSize;

    @Value("${app.sync.enabled:true}")
    private boolean syncEnabled;

    @Value("${app.chunk.size:512}")
    private int chunkSize;

    @Value("${app.chunk.overlap:50}")
    private int overlap;

    @Value("${app.hybrid.vector-weight:0.7}")
    private double vectorWeight;

    @Value("${app.hybrid.bm25-weight:0.3}")
    private double bm25Weight;

    @Value("${app.hybrid.top-k:20}")
    private int topK;

    public int getBatchSize() {
        return batchSize;
    }

    public boolean isSyncEnabled() {
        return syncEnabled;
    }

    public int getChunkSize() {
        return chunkSize;
    }

    public int getOverlap() {
        return overlap;
    }

    public double getVectorWeight() {
        return vectorWeight;
    }

    public double getBm25Weight() {
        return bm25Weight;
    }

    public int getTopK() {
        return topK;
    }
}