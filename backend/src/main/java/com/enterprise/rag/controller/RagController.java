package com.enterprise.rag.controller;

import com.enterprise.rag.model.QueryLog;
import com.enterprise.rag.model.dto.RagQueryDTO;
import com.enterprise.rag.model.dto.RagResponseDTO;
import com.enterprise.rag.repository.QueryLogRepository;
import com.enterprise.rag.service.RagChatService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * RAG Controller
 * Handles RAG queries and chat interactions
 */
@RestController
@RequestMapping("/rag")
@RequiredArgsConstructor
@Slf4j
public class RagController {

    private final RagChatService ragChatService;
    private final QueryLogRepository queryLogRepository;

    /**
     * Process RAG query
     */
    @PostMapping("/query")
    public ResponseEntity<RagResponseDTO> query(@RequestBody RagQueryDTO queryDTO) {
        log.info("Received RAG query: {}", queryDTO.getQuery());
        
        try {
            RagResponseDTO response = ragChatService.processQuery(queryDTO);
            
            // Log query
            logQuery(queryDTO, response);
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("RAG query failed: {}", e.getMessage());
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * Simple chat endpoint
     */
    @PostMapping("/chat")
    public ResponseEntity<Map<String, Object>> chat(@RequestBody Map<String, String> request) {
        String question = request.get("question");
        String context = request.getOrDefault("context", "");
        String sessionId = request.getOrDefault("sessionId", "default");

        log.info("Received chat request in session: {}", sessionId);
        
        try {
            long startTime = System.currentTimeMillis();
            String response = ragChatService.query(question, context);
            long latencyMs = System.currentTimeMillis() - startTime;

            // Log query
            QueryLog queryLog = QueryLog.builder()
                    .queryText(question)
                    .responseText(response)
                    .modelUsed("gpt-4-turbo-preview")
                    .latencyMs((int) latencyMs)
                    .searchMethod("simple")
                    .sessionId(sessionId)
                    .build();
            queryLogRepository.save(queryLog);

            Map<String, Object> result = new HashMap<>();
            result.put("response", response);
            result.put("latencyMs", latencyMs);
            result.put("sessionId", sessionId);

            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("Chat failed: {}", e.getMessage());
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * Get recent queries for session
     */
    @GetMapping("/history/{sessionId}")
    public ResponseEntity<List<Map<String, Object>>> getQueryHistory(
            @PathVariable String sessionId,
            @RequestParam(defaultValue = "20") int limit) {
        
        return queryLogRepository.findBySessionIdOrderByCreatedAtDesc(
                sessionId, org.springframework.data.domain.PageRequest.of(0, limit))
                .map(queries -> queries.map(q -> {
                    Map<String, Object> map = new HashMap<>();
                    map.put("id", q.getId());
                    map.put("query", q.getQueryText());
                    map.put("response", q.getResponseText());
                    map.put("createdAt", q.getCreatedAt());
                    map.put("latencyMs", q.getLatencyMs());
                    return map;
                }).toList())
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.ok(List.of()));
    }

    /**
     * Get query statistics
     */
    @GetMapping("/stats")
    public ResponseEntity<Map<String, Object>> getQueryStats() {
        long totalQueries = queryLogRepository.count();
        Double avgLatency = queryLogRepository.averageLatencySince(
                java.time.LocalDateTime.now().minusDays(7));
        List<Object[]> byMethod = queryLogRepository.countBySearchMethod();

        Map<String, Object> stats = new HashMap<>();
        stats.put("totalQueries", totalQueries);
        stats.put("avgLatency7d", avgLatency != null ? avgLatency : 0);
        stats.put("byMethod", byMethod.stream()
                .map(row -> Map.of("method", row[0], "count", row[1]))
                .toList());

        return ResponseEntity.ok(stats);
    }

    private void logQuery(RagQueryDTO queryDTO, RagResponseDTO response) {
        QueryLog queryLog = QueryLog.builder()
                .queryText(queryDTO.getQuery())
                .responseText(response.getResponse())
                .modelUsed(response.getModelUsed())
                .latencyMs(response.getLatencyMs() != null ? response.getLatencyMs().intValue() : 0)
                .searchMethod(response.getSearchMethod())
                .topKResults(queryDTO.getTopK())
                .rerankingApplied(queryDTO.getEnableReranking())
                .sessionId(queryDTO.getSessionId())
                .userId(queryDTO.getUserId())
                .sources(queryDTO.getDocumentIds() != null ? 
                        List.of() : List.of())
                .build();
        
        queryLogRepository.save(queryLog);
    }
}