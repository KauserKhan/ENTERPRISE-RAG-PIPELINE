package com.enterprise.rag.etl;

import com.enterprise.rag.model.Document;
import com.enterprise.rag.model.DocumentChunk;
import com.enterprise.rag.model.IngestionJob;
import com.enterprise.rag.model.dto.UploadResponseDTO;
import com.enterprise.rag.repository.DocumentChunkRepository;
import com.enterprise.rag.repository.DocumentRepository;
import com.enterprise.rag.repository.IngestionJobRepository;
import com.enterprise.rag.service.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

/**
 * ETL Pipeline Service
 * Handles async document ingestion with chunking, embedding, and indexing
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class IngestionPipeline {

    private final DocumentRepository documentRepository;
    private final DocumentChunkRepository chunkRepository;
    private final IngestionJobRepository jobRepository;
    private final DocumentParserService parserService;
    private final DocumentChunkingService chunkingService;
    private final EmbeddingService embeddingService;
    private final PineconeService pineconeService;
    private final AppConfig appConfig;

    @Qualifier("documentProcessingExecutor")
    private final Executor documentProcessingExecutor;

    /**
     * Process document upload with async ingestion
     */
    public UploadResponseDTO processUpload(MultipartFile file, String createdBy) throws IOException {
        // Parse document
        DocumentParserService.DocumentContent content = parserService.parse(file);

        // Check for duplicate
        if (documentRepository.existsByChecksum(content.checksum())) {
            return UploadResponseDTO.builder()
                    .title(content.fileName())
                    .status("DUPLICATE")
                    .message("Document with same content already exists")
                    .build();
        }

        // Save document entity
        Document document = Document.builder()
                .title(content.fileName())
                .content(content.content())
                .filePath(file.getOriginalFilename())
                .fileType(content.fileType())
                .fileSize(content.fileSize())
                .wordCount(content.wordCount())
                .checksum(content.checksum())
                .createdBy(createdBy)
                .ingestionStatus("PENDING")
                .metadata(Map.of(
                        "originalSize", content.fileSize(),
                        "checksum", content.checksum()
                ))
                .build();

        document = documentRepository.save(document);

        // Create ingestion job
        IngestionJob job = IngestionJob.builder()
                .documentId(document.getId())
                .jobType("INGESTION")
                .status("QUEUED")
                .build();

        job = jobRepository.save(job);

        // Start async processing
        processDocumentAsync(document.getId(), job.getId());

        return UploadResponseDTO.builder()
                .documentId(document.getId())
                .title(content.fileName())
                .status("PROCESSING")
                .message("Document queued for ingestion")
                .jobId(job.getId())
                .build();
    }

    /**
     * Process document asynchronously
     */
    @Async("documentProcessingExecutor")
    public CompletableFuture<Void> processDocumentAsync(UUID documentId, UUID jobId) {
        try {
            log.info("Starting async ingestion for document {} (job {})", documentId, jobId);

            // Update job status
            updateJobStatus(jobId, "PROCESSING", 0);

            // Get document
            Document document = documentRepository.findById(documentId)
                    .orElseThrow(() -> new RuntimeException("Document not found"));

            // Phase 1: Chunking
            updateJobStatus(jobId, "PROCESSING", 10);
            List<String> chunks = chunkingService.chunkText(document.getContent());

            // Update job with chunk count
            IngestionJob job = jobRepository.findById(jobId).orElseThrow();
            job.setTotalChunks(chunks.size());
            jobRepository.save(job);

            updateJobStatus(jobId, "PROCESSING", 30);

            // Phase 2: Create chunk entities (without embeddings first)
            List<DocumentChunk> chunkEntities = chunkingService.createChunks(documentId, chunks);
            chunkRepository.saveAll(chunkEntities);
            log.info("Created {} chunks for document {}", chunkEntities.size(), documentId);

            updateJobStatus(jobId, "PROCESSING", 50);

            // Phase 3: Generate embeddings in batches
            int batchSize = appConfig.getBatchSize();
            List<DocumentChunk> allChunks = chunkRepository.findByDocumentId(documentId);

            for (int i = 0; i < allChunks.size(); i += batchSize) {
                int end = Math.min(i + batchSize, allChunks.size());
                List<DocumentChunk> batch = allChunks.subList(i, end);

                // Generate embeddings
                List<String> texts = batch.stream()
                        .map(DocumentChunk::getChunkText)
                        .toList();

                List<float[]> embeddings = embeddingService.generateEmbeddings(texts);

                // Update chunks with embeddings
                for (int j = 0; j < batch.size(); j++) {
                    batch.get(j).setEmbedding(embeddings.get(j));
                    batch.get(j).setEmbeddingModel(embeddingService.getModelName());
                }

                chunkRepository.saveAll(batch);
                log.debug("Embedded batch {}-{} for document {}", i, end, documentId);

                // Update progress
                int progress = 50 + (int) ((end * 50.0) / allChunks.size());
                updateJobStatus(jobId, "PROCESSING", progress);
            }

            updateJobStatus(jobId, "PROCESSING", 80);

            // Phase 4: Sync to Pinecone
            if (appConfig.isSyncEnabled()) {
                syncToPinecone(documentId);
            }

            // Phase 5: Mark as completed
            document.setIngestionStatus("COMPLETED");
            document.setIngestedAt(LocalDateTime.now());
            documentRepository.save(document);

            updateJobStatus(jobId, "COMPLETED", 100);
            log.info("Completed ingestion for document {}", documentId);

        } catch (Exception e) {
            log.error("Ingestion failed for document {}: {}", documentId, e.getMessage());
            handleIngestionError(documentId, jobId, e);
        }

        return CompletableFuture.completedFuture(null);
    }

    /**
     * Sync document chunks to Pinecone
     */
    private void syncToPinecone(UUID documentId) {
        List<DocumentChunk> chunks = chunkRepository.findByDocumentId(documentId);
        
        int batchSize = appConfig.getBatchSize();
        for (int i = 0; i < chunks.size(); i += batchSize) {
            int end = Math.min(i + batchSize, chunks.size());
            List<DocumentChunk> batch = chunks.subList(i, end);
            
            pineconeService.upsertChunks(batch);
            
            // Mark as indexed
            for (DocumentChunk chunk : batch) {
                chunk.setIndexedInPinecone(true);
                chunk.setPineconeId(chunk.getId().toString());
            }
            chunkRepository.saveAll(batch);
        }

        log.info("Synced {} chunks to Pinecone for document {}", chunks.size(), documentId);
    }

    /**
     * Update job status
     */
    private void updateJobStatus(UUID jobId, String status, int progress) {
        jobRepository.findById(jobId).ifPresent(job -> {
            job.setStatus(status);
            job.setProgress(progress);
            if ("PROCESSING".equals(status) && job.getStartedAt() == null) {
                job.setStartedAt(LocalDateTime.now());
            }
            jobRepository.save(job);
        });
    }

    /**
     * Handle ingestion errors
     */
    private void handleIngestionError(UUID documentId, UUID jobId, Exception e) {
        documentRepository.findById(documentId).ifPresent(doc -> {
            doc.setIngestionStatus("FAILED");
            doc.setIngestionError(e.getMessage());
            documentRepository.save(doc);
        });

        jobRepository.findById(jobId).ifPresent(job -> {
            job.setStatus("FAILED");
            job.setErrorMessage(e.getMessage());
            job.setCompletedAt(LocalDateTime.now());
            jobRepository.save(job);
        });
    }

    /**
     * Get ingestion job status
     */
    public IngestionJob getJobStatus(UUID jobId) {
        return jobRepository.findById(jobId).orElse(null);
    }

    /**
     * Get ingestion jobs for document
     */
    public List<IngestionJob> getDocumentJobs(UUID documentId) {
        return jobRepository.findByDocumentIdOrderByCreatedAtDesc(documentId);
    }
}