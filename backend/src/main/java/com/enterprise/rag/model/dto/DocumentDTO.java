package com.enterprise.rag.model.dto;

import lombok.*;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

/**
 * Document DTO for API responses
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DocumentDTO {
    private UUID id;
    private String title;
    private String content;
    private String filePath;
    private String fileType;
    private Long fileSize;
    private Integer wordCount;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime ingestedAt;
    private String ingestionStatus;
    private String ingestionError;
    private Map<String, Object> metadata;
    private Integer chunkCount;
}