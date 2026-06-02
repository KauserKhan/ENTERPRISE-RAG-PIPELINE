package com.enterprise.rag.model.dto;

import lombok.*;

import java.util.UUID;

/**
 * Upload Response DTO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UploadResponseDTO {
    private UUID documentId;
    private String title;
    private String status;
    private String message;
    private UUID jobId;
}