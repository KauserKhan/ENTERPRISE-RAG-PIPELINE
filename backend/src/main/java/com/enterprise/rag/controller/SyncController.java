package com.enterprise.rag.controller;

import com.enterprise.rag.model.DocumentChunk;
import com.enterprise.rag.repository.DocumentChunkRepository;
import com.enterprise.rag.service.PineconeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Sync Controller
 * Handles synchronization between pgvector and Pinecone
 */
@RestController
@RequestMapping("/sync")
@RequiredArgsConstructor
@Slf4j
public class SyncController {

    private final PineconeService pineconeService;
    private final DocumentChunkRepository chunkRepository;

    /**
     * Sync all unindexed chunks to Pinecone
     */
    @PostMapping("/pinecone")
    public ResponseEntity<Map<String, Object>> syncToPinecone(
            @RequestParam(defaultValue = "100") int batchSize) {
        
        log.info("Starting Pinecone sync with batch size {}", batchSize);
        long startTime = System.currentTimeMillis();

        List<DocumentChunk> unindexedChunks = chunkRepository.findUnindexedChunks();
        int totalSynced = 0;
        int totalFailed = 0;

        for (int i = 0; i < unindexedChunks.size(); i += batchSize) {
            int end = Math.min(i + batchSize, unindexedChunks.size());
            List<DocumentChunk> batch = unindexedChunks.subList(i, end);

            try {
                pineconeService.upsertChunks(batch);
                
                // Mark as indexed
                for (DocumentChunk chunk : batch) {
                    chunk.setIndexedInPinecone(true);
                    chunk.setPineconeId(chunk.getId().toString());
                }
                chunkRepository.saveAll(batch);
                
                totalSynced += batch.size();
                log.info("Synced batch {}-{} (total: {})", i, end, totalSynced);
                
            } catch (Exception e) {
                log.error("Failed to sync batch {}-{}: {}", i, end, e.getMessage());
                totalFailed += batch.size();
            }
        }

        long endTime = System.currentTimeMillis();
        log.info("Sync completed. Synced: {}, Failed: {}, Time: {}ms", 
                totalSynced, totalFailed, endTime - startTime);

        Map<String, Object> response = new HashMap<>();
        response.put("totalSynced", totalSynced);
        response.put("totalFailed", totalFailed);
        response.put("elapsedMs", endTime - startTime);
        response.put("remainingUnindexed", chunkRepository.findUnindexedChunks().size());

        return ResponseEntity.ok(response);
    }

    /**
     * Sync specific document to Pinecone
     */
    @PostMapping("/pinecone/{documentId}")
    public ResponseEntity<Map<String, Object>> syncDocument(@PathVariable UUID documentId) {
        log.info("Syncing document {} to Pinecone", documentId);
        long startTime = System.currentTimeMillis();

        List<DocumentChunk> chunks = chunkRepository.findByDocumentId(documentId);

        try {
            pineconeService.upsertChunks(chunks);
            
            // Mark as indexed
            for (DocumentChunk chunk : chunks) {
                chunk.setIndexedInPinecone(true);
                chunk.setPineconeId(chunk.getId().toString());
            }
            chunkRepository.saveAll(chunks);

            long endTime = System.currentTimeMillis();
            
            Map<String, Object> response = new HashMap<>();
            response.put("documentId", documentId);
            response.put("chunksSynced", chunks.size());
            response.put("elapsedMs", endTime - startTime);
            response.put("success", true);

            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            log.error("Failed to sync document {}: {}", documentId, e.getMessage());
            
            Map<String, Object> response = new HashMap<>();
            response.put("documentId", documentId);
            response.put("success", false);
            response.put("error", e.getMessage());

            return ResponseEntity.internalServerError().body(response);
        }
    }

    /**
     * Get sync status
     */
    @GetMapping("/status")
    public ResponseEntity<Map<String, Object>> getSyncStatus() {
        long totalChunks = chunkRepository.count();
        long embeddedChunks = chunkRepository.countByEmbeddingIsNotNull();
        long indexedPinecone = chunkRepository.countByIndexedInPineconeTrue();
        long unindexed = chunkRepository.findUnindexedChunks().size();

        PineconeService.PineconeIndexStats pineconeStats = pineconeService.getIndexStats();

        Map<String, Object> status = new HashMap<>();
        status.put("totalChunks", totalChunks);
        status.put("embeddedChunks", embeddedChunks);
        status.put("indexedInPinecone", indexedPinecone);
        status.put("unindexed", unindexed);
        status.put("pineconeTotalVectors", pineconeStats.totalVectors());
        status.put("pineconeFullness", pineconeStats.fullness());

        return ResponseEntity.ok(status);
    }

    /**
     * Delete document from Pinecone
     */
    @DeleteMapping("/pinecone/{documentId}")
    public ResponseEntity<Map<String, Object>> deleteFromPinecone(@PathVariable UUID documentId) {
        try {
            pineconeService.deleteByDocumentId(documentId);
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("documentId", documentId);
            response.put("message", "Deleted from Pinecone");

            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            log.error("Failed to delete document {} from Pinecone: {}", documentId, e.getMessage());
            
            Map<String, Object> response = new HashMap<>();
            response.put("success", false);
            response.put("error", e.getMessage());

            return ResponseEntity.internalServerError().body(response);
        }
    }
}