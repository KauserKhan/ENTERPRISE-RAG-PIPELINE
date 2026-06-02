package com.enterprise.rag.controller;

import com.enterprise.rag.etl.IngestionPipeline;
import com.enterprise.rag.model.Document;
import com.enterprise.rag.model.DocumentChunk;
import com.enterprise.rag.model.IngestionJob;
import com.enterprise.rag.model.dto.DocumentDTO;
import com.enterprise.rag.model.dto.UploadResponseDTO;
import com.enterprise.rag.repository.DocumentChunkRepository;
import com.enterprise.rag.repository.DocumentRepository;
import com.enterprise.rag.service.PineconeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Document Controller
 * Handles document upload, retrieval, and management
 */
@RestController
@RequestMapping("/documents")
@RequiredArgsConstructor
@Slf4j
public class DocumentController {

    private final IngestionPipeline ingestionPipeline;
    private final DocumentRepository documentRepository;
    private final DocumentChunkRepository chunkRepository;
    private final PineconeService pineconeService;

    /**
     * Upload a document for processing
     */
    @PostMapping("/upload")
    public ResponseEntity<UploadResponseDTO> uploadDocument(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "createdBy", defaultValue = "system") String createdBy) {
        
        try {
            log.info("Received upload request for file: {}", file.getOriginalFilename());
            UploadResponseDTO response = ingestionPipeline.processUpload(file, createdBy);
            
            return ResponseEntity.status(HttpStatus.ACCEPTED).body(response);
        } catch (IOException e) {
            log.error("Failed to upload document: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(UploadResponseDTO.builder()
                            .title(file.getOriginalFilename())
                            .status("ERROR")
                            .message("Failed to process document: " + e.getMessage())
                            .build());
        }
    }

    /**
     * Get all documents with pagination
     */
    @GetMapping
    public ResponseEntity<Map<String, Object>> getAllDocuments(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "DESC") String sortDir) {
        
        Sort sort = sortDir.equalsIgnoreCase("ASC") 
                ? Sort.by(sortBy).ascending() 
                : Sort.by(sortBy).descending();
        
        Page<Document> documents = documentRepository.findAll(PageRequest.of(page, size, sort));
        
        List<DocumentDTO> content = documents.getContent().stream()
                .map(this::toDTO)
                .collect(Collectors.toList());

        Map<String, Object> response = new HashMap<>();
        response.put("content", content);
        response.put("totalElements", documents.getTotalElements());
        response.put("totalPages", documents.getTotalPages());
        response.put("currentPage", documents.getNumber());
        response.put("size", documents.getSize());

        return ResponseEntity.ok(response);
    }

    /**
     * Get document by ID
     */
    @GetMapping("/{id}")
    public ResponseEntity<DocumentDTO> getDocument(@PathVariable UUID id) {
        return documentRepository.findById(id)
                .map(this::toDTO)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Get document chunks
     */
    @GetMapping("/{id}/chunks")
    public ResponseEntity<List<Map<String, Object>>> getDocumentChunks(@PathVariable UUID id) {
        List<DocumentChunk> chunks = chunkRepository.findByDocumentIdOrderByChunkIndexAsc(id);
        
        List<Map<String, Object>> result = chunks.stream()
                .map(chunk -> {
                    Map<String, Object> map = new HashMap<>();
                    map.put("id", chunk.getId());
                    map.put("chunkIndex", chunk.getChunkIndex());
                    map.put("chunkText", chunk.getChunkText());
                    map.put("hasEmbedding", chunk.getEmbedding() != null);
                    map.put("indexedInPinecone", chunk.getIndexedInPinecone());
                    return map;
                })
                .collect(Collectors.toList());

        return ResponseEntity.ok(result);
    }

    /**
     * Delete document
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, Object>> deleteDocument(@PathVariable UUID id) {
        Document document = documentRepository.findById(id).orElse(null);
        
        if (document == null) {
            return ResponseEntity.notFound().build();
        }

        // Delete from Pinecone
        try {
            pineconeService.deleteByDocumentId(id);
        } catch (Exception e) {
            log.warn("Failed to delete from Pinecone: {}", e.getMessage());
        }

        // Delete from PostgreSQL (cascades to chunks)
        documentRepository.delete(document);

        Map<String, Object> response = new HashMap<>();
        response.put("message", "Document deleted successfully");
        response.put("documentId", id);

        return ResponseEntity.ok(response);
    }

    /**
     * Get document ingestion status
     */
    @GetMapping("/{id}/status")
    public ResponseEntity<Map<String, Object>> getDocumentStatus(@PathVariable UUID id) {
        Document document = documentRepository.findById(id).orElse(null);
        
        if (document == null) {
            return ResponseEntity.notFound().build();
        }

        List<IngestionJob> jobs = ingestionPipeline.getDocumentJobs(id);

        Map<String, Object> response = new HashMap<>();
        response.put("documentId", id);
        response.put("status", document.getIngestionStatus());
        response.put("title", document.getTitle());
        response.put("createdAt", document.getCreatedAt());
        response.put("ingestedAt", document.getIngestedAt());
        response.put("jobs", jobs.stream().map(job -> {
            Map<String, Object> jobMap = new HashMap<>();
            jobMap.put("id", job.getId());
            jobMap.put("status", job.getStatus());
            jobMap.put("progress", job.getProgress());
            jobMap.put("totalChunks", job.getTotalChunks());
            jobMap.put("processedChunks", job.getProcessedChunks());
            return jobMap;
        }).collect(Collectors.toList()));

        return ResponseEntity.ok(response);
    }

    /**
     * Search documents by keyword
     */
    @GetMapping("/search")
    public ResponseEntity<List<DocumentDTO>> searchDocuments(
            @RequestParam String keyword,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        
        Page<Document> documents = documentRepository.searchByKeyword(
                keyword, PageRequest.of(page, size));
        
        List<DocumentDTO> content = documents.getContent().stream()
                .map(this::toDTO)
                .collect(Collectors.toList());

        return ResponseEntity.ok(content);
    }

    private DocumentDTO toDTO(Document document) {
        Long chunkCount = chunkRepository.countByDocumentId(document.getId());
        
        return DocumentDTO.builder()
                .id(document.getId())
                .title(document.getTitle())
                .content(document.getContent())
                .filePath(document.getFilePath())
                .fileType(document.getFileType())
                .fileSize(document.getFileSize())
                .wordCount(document.getWordCount())
                .createdAt(document.getCreatedAt())
                .updatedAt(document.getUpdatedAt())
                .ingestedAt(document.getIngestedAt())
                .ingestionStatus(document.getIngestionStatus())
                .ingestionError(document.getIngestionError())
                .metadata(document.getMetadata())
                .chunkCount(chunkCount != null ? chunkCount.intValue() : 0)
                .build();
    }
}