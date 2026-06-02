package com.enterprise.rag.model.dto;

import lombok.*;
import java.time.LocalDateTime;
import java.util.Map;

/**
 * Benchmark Result DTO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BenchmarkResultDTO {
    private String benchmarkName;
    private Integer vectorCount;
    private Integer queryCount;
    private Float avgLatencyMs;
    private Float p50LatencyMs;
    private Float p95LatencyMs;
    private Float p99LatencyMs;
    private Float recallAt10;
    private Float mrr;
    private Float ndcg;
    private Float storageMb;
    private Float indexSizeMb;
    private Map<String, Object> config;
    private LocalDateTime createdAt;
    private String status;
    private String message;
}