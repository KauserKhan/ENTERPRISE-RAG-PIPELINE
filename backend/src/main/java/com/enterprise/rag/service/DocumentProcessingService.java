package com.enterprise.rag.service;

import com.enterprise.rag.model.DocumentChunk;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Document Chunker Service
 * Splits documents into chunks for embedding
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class DocumentChunkingService {

    @Value("${app.chunk.size:512}")
    private int chunkSize;

    @Value("${app.chunk.overlap:50}")
    private int overlap;

    @Value("${app.chunk.min-chunk-size:100}")
    private int minChunkSize;

    private static final Pattern SENTENCE_END = Pattern.compile("[.!?]+\\s+");
    private static final Pattern PARAGRAPH_END = Pattern.compile("\\n\\s*\\n");

    /**
     * Split text into chunks with overlap
     */
    public List<String> chunkText(String text) {
        return chunkText(text, chunkSize, overlap);
    }

    /**
     * Split text with custom chunk size and overlap
     */
    public List<String> chunkText(String text, int size, int overlapChars) {
        if (text == null || text.isEmpty()) {
            return List.of();
        }

        List<String> chunks = new ArrayList<>();
        
        // Try semantic chunking first (by sentences/paragraphs)
        List<String> semanticChunks = semanticChunk(text, size);
        
        // If semantic chunks are too large, fall back to fixed-size
        for (String semanticChunk : semanticChunks) {
            if (semanticChunk.length() <= size) {
                if (semanticChunk.length() >= minChunkSize) {
                    chunks.add(semanticChunk);
                }
            } else {
                // Split large chunk into smaller fixed-size chunks
                chunks.addAll(fixedSizeChunk(semanticChunk, size, overlapChars));
            }
        }

        return chunks;
    }

    /**
     * Semantic chunking based on sentences and paragraphs
     */
    private List<String> semanticChunk(String text, int targetSize) {
        List<String> chunks = new ArrayList<>();
        StringBuilder currentChunk = new StringBuilder();
        int currentLength = 0;

        // Split by paragraphs first
        String[] paragraphs = PARAGRAPH_END.split(text);

        for (String paragraph : paragraphs) {
            paragraph = paragraph.trim();
            if (paragraph.isEmpty()) continue;

            // Split paragraph into sentences
            String[] sentences = SENTENCE_END.split(paragraph);

            for (String sentence : sentences) {
                sentence = sentence.trim();
                if (sentence.isEmpty()) continue;

                int sentenceLength = sentence.length();

                if (currentLength + sentenceLength > targetSize && currentLength > 0) {
                    // Save current chunk and start new one
                    String chunkText = currentChunk.toString().trim();
                    if (chunkText.length() >= minChunkSize) {
                        chunks.add(chunkText);
                    }
                    currentChunk = new StringBuilder();
                    currentLength = 0;
                }

                // Handle very long sentences
                if (sentenceLength > targetSize) {
                    if (currentLength > 0) {
                        String chunkText = currentChunk.toString().trim();
                        if (chunkText.length() >= minChunkSize) {
                            chunks.add(chunkText);
                        }
                        currentChunk = new StringBuilder();
                        currentLength = 0;
                    }
                    // Split long sentence
                    chunks.addAll(fixedSizeChunk(sentence, targetSize, overlap));
                    continue;
                }

                currentChunk.append(sentence).append(". ");
                currentLength += sentenceLength + 2;
            }

            // Add paragraph break
            if (currentChunk.length() > 0) {
                currentChunk.append("\n\n");
            }
        }

        // Add remaining chunk
        String remaining = currentChunk.toString().trim();
        if (remaining.length() >= minChunkSize) {
            chunks.add(remaining);
        }

        return chunks;
    }

    /**
     * Fixed-size chunking with character overlap
     */
    private List<String> fixedSizeChunk(String text, int size, int overlapChars) {
        List<String> chunks = new ArrayList<>();
        
        for (int i = 0; i < text.length(); i += (size - overlapChars)) {
            int end = Math.min(i + size, text.length());
            String chunk = text.substring(i, end);
            
            if (chunk.length() >= minChunkSize) {
                chunks.add(chunk);
            }
            
            if (end == text.length()) break;
        }
        
        return chunks;
    }

    /**
     * Create DocumentChunk entities from text chunks
     */
    public List<DocumentChunk> createChunks(UUID documentId, List<String> chunkTexts) {
        List<DocumentChunk> chunks = new ArrayList<>();
        
        for (int i = 0; i < chunkTexts.size(); i++) {
            String chunkText = chunkTexts.get(i);
            
            DocumentChunk chunk = DocumentChunk.builder()
                    .documentId(documentId)
                    .chunkText(chunkText)
                    .chunkIndex(i)
                    .startPosition(0)
                    .endPosition(chunkText.length())
                    .build();
            
            chunks.add(chunk);
        }
        
        return chunks;
    }
}