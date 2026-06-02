package com.enterprise.rag.service;

import com.enterprise.rag.model.dto.RagQueryDTO;
import com.enterprise.rag.model.dto.RagResponseDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

/**
 * RAG Chat Service
 * Handles RAG query processing and response generation
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class RagChatService {

    private final ChatClient chatClient;
    private final HybridSearchService hybridSearchService;
    private final EmbeddingService embeddingService;

    /**
     * Process RAG query with hybrid search
     */
    public RagResponseDTO processQuery(RagQueryDTO queryDTO) {
        long startTime = System.currentTimeMillis();

        try {
            // Perform hybrid search
            HybridSearchService.HybridSearchResult searchResult = 
                    hybridSearchService.search(queryDTO.getQuery(), 
                            queryDTO.getTopK() != null ? queryDTO.getTopK() : 10);

            // Build context from retrieved chunks
            String context = buildContext(searchResult);

            // Generate response using ChatGPT with context
            String response = generateResponse(queryDTO.getQuery(), context);

            long endTime = System.currentTimeMillis();

            // Build source documents
            List<RagResponseDTO.SourceDocument> sources = searchResult.getItems().stream()
                    .map(item -> RagResponseDTO.SourceDocument.builder()
                            .chunkText(truncateText(item.getChunk().getChunkText(), 500))
                            .documentTitle("Document " + item.getChunk().getDocumentId())
                            .score(item.getCombinedScore())
                            .vectorScore(item.getVectorScore())
                            .bm25Score(item.getBm25Score())
                            .chunkIndex(item.getChunk().getChunkIndex())
                            .build())
                    .collect(Collectors.toList());

            return RagResponseDTO.builder()
                    .response(response)
                    .sources(sources)
                    .searchMethod(searchResult.getMethod())
                    .totalChunksRetrieved(searchResult.getItems().size())
                    .confidence(calculateConfidence(searchResult))
                    .latencyMs(endTime - startTime)
                    .modelUsed("gpt-4-turbo-preview")
                    .build();

        } catch (Exception e) {
            log.error("RAG query processing failed: {}", e.getMessage());
            throw new RuntimeException("Failed to process RAG query", e);
        }
    }

    /**
     * Process simple RAG query (returns response with sources)
     */
    public String query(String question, String context) {
        return generateResponse(question, context);
    }

    /**
     * Generate response using ChatGPT with context
     */
    private String generateResponse(String question, String context) {
        String prompt = buildPrompt(question, context);
        
        return chatClient.prompt()
                .user(prompt)
                .call()
                .content();
    }

    /**
     * Build context string from search results
     */
    private String buildContext(HybridSearchService.HybridSearchResult searchResult) {
        StringBuilder context = new StringBuilder();
        context.append("Context from retrieved documents:\n\n");

        for (int i = 0; i < searchResult.getItems().size(); i++) {
            var item = searchResult.getItems().get(i);
            context.append(String.format("[%d] %s\n\n", 
                    i + 1, 
                    item.getChunk().getChunkText()));
        }

        return context.toString();
    }

    /**
     * Build prompt for ChatGPT
     */
    private String buildPrompt(String question, String context) {
        return String.format("""
            You are a helpful AI assistant. Use the following context to answer the question accurately.
            If the context doesn't contain the answer, say you don't know.
            
            Context:
            %s
            
            Question: %s
            
            Answer:
            """, context, question);
    }

    /**
     * Calculate confidence score based on search results
     */
    private double calculateConfidence(HybridSearchService.HybridSearchResult searchResult) {
        if (searchResult.getItems().isEmpty()) {
            return 0.0;
        }

        double avgScore = searchResult.getItems().stream()
                .mapToDouble(HybridSearchService.HybridSearchResult.SearchResultItem::getCombinedScore)
                .average()
                .orElse(0.0);

        // Normalize to 0-1 range
        return Math.min(1.0, avgScore);
    }

    /**
     * Truncate text to specified length
     */
    private String truncateText(String text, int maxLength) {
        if (text == null) return "";
        if (text.length() <= maxLength) return text;
        return text.substring(0, maxLength) + "...";
    }
}