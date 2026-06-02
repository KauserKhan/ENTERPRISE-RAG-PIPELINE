package com.enterprise.rag.repository;

import com.enterprise.rag.model.BenchmarkResult;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

/**
 * Benchmark Result Repository
 */
@Repository
public interface BenchmarkResultRepository extends JpaRepository<BenchmarkResult, UUID> {

    List<BenchmarkResult> findByBenchmarkNameOrderByCreatedAtDesc(String benchmarkName);

    @Query("SELECT b FROM BenchmarkResult b ORDER BY b.createdAt DESC")
    List<BenchmarkResult> findAllOrderByCreatedAtDesc();

    @Query("SELECT b FROM BenchmarkResult b WHERE b.benchmarkName = :name ORDER BY b.vectorCount ASC")
    List<BenchmarkResult> findByNameOrderByVectorCount(String name);

    @Query("SELECT b FROM BenchmarkResult b WHERE b.createdAt >= CURRENT_DATE - INTERVAL '30 days'")
    List<BenchmarkResult> findRecentResults();
}