package com.enterprise.rag.service;

import org.springframework.stereotype.Service;
import java.util.*;

/**
 * BM25 Service
 * Implements Okapi BM25 algorithm for keyword search scoring
 * BM25 is a ranking function used for information retrieval
 */
@Service
public class BM25Service {

    private static final double DEFAULT_K1 = 1.5;
    private static final double DEFAULT_B = 0.75;
    private static final double EPSILON = 0.25;

    private final Map<String, Map<String, Double>> invertedIndex = new HashMap<>();
    private final Map<String, Integer> documentLengths = new HashMap<>();
    private final List<String> documentIds = new ArrayList<>();
    private int avgDocumentLength = 0;
    private int totalDocuments = 0;

    /**
     * Build BM25 index from documents
     */
    public void buildIndex(List<BM25Document> documents) {
        invertedIndex.clear();
        documentLengths.clear();
        documentIds.clear();

        int totalLength = 0;
        totalDocuments = documents.size();

        for (int i = 0; i < documents.size(); i++) {
            BM25Document doc = documents.get(i);
            String docId = doc.getId();
            documentIds.add(docId);
            
            int docLength = doc.getText().split("\\s+").length;
            documentLengths.put(docId, docLength);
            totalLength += docLength;

            // Tokenize and build inverted index
            Set<String> tokens = tokenize(doc.getText());
            Map<String, Integer> termFreq = new HashMap<>();
            
            for (String token : tokens) {
                termFreq.put(token, termFreq.getOrDefault(token, 0) + 1);
            }

            for (Map.Entry<String, Integer> entry : termFreq.entrySet()) {
                String term = entry.getKey();
                int freq = entry.getValue();
                
                invertedIndex.computeIfAbsent(term, k -> new HashMap<>());
                invertedIndex.get(term).put(docId, (double) freq);
            }
        }

        avgDocumentLength = totalDocuments > 0 ? totalLength / totalDocuments : 0;
    }

    /**
     * Search using BM25 and return scored documents
     */
    public List<BM25SearchResult> search(String query, int topK) {
        return search(query, topK, DEFAULT_K1, DEFAULT_B);
    }

    /**
     * Search with custom BM25 parameters
     */
    public List<BM25SearchResult> search(String query, int topK, double k1, double b) {
        List<String> queryTokens = tokenize(query);
        
        // Calculate BM25 score for each document
        Map<String, Double> scores = new HashMap<>();
        
        for (String docId : documentIds) {
            double score = calculateBM25Score(queryTokens, docId, k1, b);
            if (score > 0) {
                scores.put(docId, score);
            }
        }

        // Sort by score and take top K
        return scores.entrySet().stream()
                .sorted(Map.Entry.<String, Double>comparingByValue().reversed())
                .limit(topK)
                .map(entry -> new BM25SearchResult(entry.getKey(), entry.getValue()))
                .toList();
    }

    /**
     * Calculate BM25 score for a single document
     */
    private double calculateBM25Score(List<String> queryTokens, String docId, double k1, double b) {
        double score = 0.0;
        int docLength = documentLengths.getOrDefault(docId, 0);
        
        for (String term : queryTokens) {
            Map<String, Double> termDocs = invertedIndex.get(term);
            if (termDocs == null) continue;

            Double tf = termDocs.get(docId);
            if (tf == null) continue;

            // Term frequency component
            double tfComponent = (tf * (k1 + 1)) / (tf + k1 * (1 - b + b * docLength / avgDocumentLength));
            
            // Inverse document frequency component
            int docFreq = termDocs.size();
            double idf = Math.log((totalDocuments - docFreq + 0.5) / (docFreq + 0.5) + 1);
            
            score += idf * tfComponent;
        }

        return score;
    }

    /**
     * Tokenize text into lowercase tokens
     */
    private List<String> tokenize(String text) {
        return Arrays.stream(text.toLowerCase().split("[^a-z0-9]+"))
                .filter(s -> !s.isEmpty())
                .toList();
    }

    /**
     * Get IDF for a term
     */
    public double getIDF(String term) {
        Map<String, Double> termDocs = invertedIndex.get(term.toLowerCase());
        if (termDocs == null) {
            return 0;
        }
        int docFreq = termDocs.size();
        return Math.log((totalDocuments - docFreq + 0.5) / (docFreq + 0.5) + 1);
    }

    /**
     * BM25 Document class
     */
    public static class BM25Document {
        private final String id;
        private final String text;

        public BM25Document(String id, String text) {
            this.id = id;
            this.text = text;
        }

        public String getId() { return id; }
        public String getText() { return text; }
    }

    /**
     * BM25 Search Result
     */
    public static class BM25SearchResult {
        private final String docId;
        private final double score;

        public BM25SearchResult(String docId, double score) {
            this.docId = docId;
            this.score = score;
        }

        public String getDocId() { return docId; }
        public double getScore() { return score; }
    }
}