package com.enterprise.rag.service;

import com.enterprise.rag.model.DocumentChunk;
import com.enterprise.rag.repository.DocumentChunkRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Hybrid Search Service
 * Combines dense vector similarity with BM25 keyword scoring using Reciprocal Rank Fusion
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class HybridSearchService {

    private final EmbeddingService embeddingService;
    private final BM25Service bm25Service;
    private final DocumentChunkRepository chunkRepository;

    @Value("${app.hybrid.vector-weight:0.7}")
    private double vectorWeight;

    @Value("${app.hybrid.bm25-weight:0.3}")
    private double bm25Weight;

    @Value("${app.hybrid.top-k:20}")
    private int defaultTopK;

    @Value("${app.hybrid.rrf-k:60}")
    private int rrfK;

    /**
     * Perform hybrid search combining vector similarity and BM25
     */
    public HybridSearchResult search(String query, int topK) {
        long startTime = System.currentTimeMillis();

        // 1. Generate query embedding
        float[] queryEmbedding = embeddingService.generateEmbedding(query);

        // 2. Vector similarity search using pgvector
        List<DocumentChunk> vectorResults = performVectorSearch(queryEmbedding, topK * 2);

        // 3. BM25 keyword search
        List<BM25Service.BM25SearchResult> bm25Results = performBM25Search(query, topK * 2);

        // 4. Reciprocal Rank Fusion
        List<HybridSearchResult.SearchResultItem> fusedResults = 
                reciprocalRankFusion(vectorResults, bm25Results, topK);

        long endTime = System.currentTimeMillis();
        log.info("Hybrid search completed in {}ms", endTime - startTime);

        return new HybridSearchResult(fusedResults, endTime - startTime, "hybrid");
    }

    /**
     * Perform vector similarity search
     */
    private List<DocumentChunk> performVectorSearch(float[] queryEmbedding, int topK) {
        // Convert query embedding to string format for pgvector
        String queryVectorStr = Arrays.stream(queryEmbedding)
                .mapToObj(v -> String.valueOf(v))
                .collect(Collectors.joining(","));

        return chunkRepository.findTopKByVectorSimilarity(
                "[" + queryVectorStr + "]",
                topK * 2
        );
    }

    /**
     * Perform BM25 search
     */
    private List<BM25Service.BM25SearchResult> performBM25Search(String query, int topK) {
        // Get all chunks and build temporary index
        List<DocumentChunk> allChunks = chunkRepository.findAll();
        
        List<BM25Service.BM25Document> bm25Docs = allChunks.stream()
                .map(c -> new BM25Service.BM25Document(c.getId().toString(), c.getChunkText()))
                .toList();

        bm25Service.buildIndex(bm25Docs);
        
        return bm25Service.search(query, topK);
    }

    /**
     * Reciprocal Rank Fusion (RRF) algorithm
     * Combines multiple ranked lists into a single ranking
     */
    private List<HybridSearchResult.SearchResultItem> reciprocalRankFusion(
            List<DocumentChunk> vectorResults,
            List<BM25Service.BM25SearchResult> bm25Results,
            int topK) {

        // Create maps for quick lookup
        Map<String, Integer> vectorRank = new HashMap<>();
        Map<String, Double> vectorScore = new HashMap<>();
        
        for (int i = 0; i < vectorResults.size(); i++) {
            DocumentChunk chunk = vectorResults.get(i);
            String id = chunk.getId().toString();
            vectorRank.put(id, i + 1);
            // Calculate cosine similarity
            double sim = embeddingService.cosineSimilarity(chunk.getEmbedding(), 
                    vectorResults.get(0).getEmbedding());
            vectorScore.put(id, sim);
        }

        Map<String, Integer> bm25Rank = new HashMap<>();
        Map<String, Double> bm25Score = new HashMap<>();
        
        for (int i = 0; i < bm25Results.size(); i++) {
            BM25Service.BM25SearchResult result = bm25Results.get(i);
            bm25Rank.put(result.getDocId(), i + 1);
            bm25Score.put(result.getDocId(), result.getScore());
        }

        // Calculate RRF scores
        Map<String, Double> rrfScores = new HashMap<>();
        Set<String> allDocIds = new HashSet<>();
        allDocIds.addAll(vectorRank.keySet());
        allDocIds.addAll(bm25Rank.keySet());

        for (String docId : allDocIds) {
            double rrfScore = 0;
            
            if (vectorRank.containsKey(docId)) {
                rrfScore += vectorWeight / (rrfK + vectorRank.get(docId));
            }
            
            if (bm25Rank.containsKey(docId)) {
                rrfScore += bm25Weight / (rrfK + bm25Rank.get(docId));
            }
            
            rrfScores.put(docId, rrfScore);
        }

        // Sort by RRF score and create result items
        List<HybridSearchResult.SearchResultItem> results = new ArrayList<>();
        
        for (DocumentChunk chunk : vectorResults) {
            String id = chunk.getId().toString();
            Double rrfScore = rrfScores.getOrDefault(id, 0.0);
            
            results.add(new HybridSearchResult.SearchResultItem(
                    chunk,
                    rrfScore,
                    vectorScore.getOrDefault(id, 0.0),
                    bm25Score.getOrDefault(id, 0.0)
            ));
        }

        // Sort by combined RRF score
        return results.stream()
                .sorted(Comparator.comparingDouble(HybridSearchResult.SearchResultItem::getCombinedScore).reversed())
                .limit(topK)
                .collect(Collectors.toList());
    }

    /**
     * Search result container
     */
    public static class HybridSearchResult {
        private final List<SearchResultItem> items;
        private final long latencyMs;
        private final String method;

        public HybridSearchResult(List<SearchResultItem> items, long latencyMs, String method) {
            this.items = items;
            this.latencyMs = latencyMs;
            this.method = method;
        }

        public List<SearchResultItem> getItems() { return items; }
        public long getLatencyMs() { return latencyMs; }
        public String getMethod() { return method; }

        public static class SearchResultItem {
            private final DocumentChunk chunk;
            private final double combinedScore;
            private final double vectorScore;
            private final double bm25Score;

            public SearchResultItem(DocumentChunk chunk, double combinedScore, 
                                   double vectorScore, double bm25Score) {
                this.chunk = chunk;
                this.combinedScore = combinedScore;
                this.vectorScore = vectorScore;
                this.bm25Score = bm25Score;
            }

            public DocumentChunk getChunk() { return chunk; }
            public double getCombinedScore() { return combinedScore; }
            public double getVectorScore() { return vectorScore; }
            public double getBm25Score() { return bm25Score; }
        }
    }
}