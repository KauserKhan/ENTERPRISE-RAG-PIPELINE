package com.enterprise.rag.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

/**
 * Benchmark Result Entity
 * Stores benchmark metrics for different configurations
 */
@Entity
@Table(name = "benchmark_results")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BenchmarkResult {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "benchmark_name", nullable = false, length = 100)
    private String benchmarkName;

    @Column(name = "vector_count", nullable = false)
    private Integer vectorCount;

    @Column(name = "query_count", nullable = false)
    private Integer queryCount;

    @Column(name = "avg_latency_ms")
    private Float avgLatencyMs;

    @Column(name = "p50_latency_ms")
    private Float p50LatencyMs;

    @Column(name = "p95_latency_ms")
    private Float p95LatencyMs;

    @Column(name = "p99_latency_ms")
    private Float p99LatencyMs;

    @Column(name = "recall_at_10")
    private Float recallAt10;

    @Column
    private Float mrr;

    @Column
    private Float ndcg;

    @Column(name = "storage_mb")
    private Float storageMb;

    @Column(name = "index_size_mb")
    private Float indexSizeMb;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private Map<String, Object> config;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}