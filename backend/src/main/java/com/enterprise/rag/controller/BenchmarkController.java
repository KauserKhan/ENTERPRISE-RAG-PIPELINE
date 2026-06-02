package com.enterprise.rag.controller;

import com.enterprise.rag.benchmark.BenchmarkService;
import com.enterprise.rag.model.dto.BenchmarkResultDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * Benchmark Controller
 * Handles benchmark requests and results
 */
@RestController
@RequestMapping("/benchmark")
@RequiredArgsConstructor
@Slf4j
public class BenchmarkController {

    private final BenchmarkService benchmarkService;

    /**
     * Run benchmark
     */
    @PostMapping("/run")
    public ResponseEntity<Map<String, Object>> runBenchmark(
            @RequestParam(defaultValue = "comparison") String type,
            @RequestParam(defaultValue = "1000") int vectorCount) {
        
        log.info("Starting benchmark: type={}, vectors={}", type, vectorCount);
        
        benchmarkService.runBenchmark(type, vectorCount)
                .thenAccept(result -> log.info("Benchmark completed: {}", result.getStatus()));

        return ResponseEntity.accepted().body(Map.of(
                "status", "STARTED",
                "type", type,
                "vectorCount", vectorCount,
                "message", "Benchmark started. Check /benchmark/results for completion."
        ));
    }

    /**
     * Run benchmark synchronously (blocking)
     */
    @PostMapping("/run-sync")
    public ResponseEntity<BenchmarkResultDTO> runBenchmarkSync(
            @RequestParam(defaultValue = "comparison") String type,
            @RequestParam(defaultValue = "1000") int vectorCount) {
        
        log.info("Starting synchronous benchmark: type={}, vectors={}", type, vectorCount);
        
        return benchmarkService.runBenchmark(type, vectorCount)
                .join()
                .toBuilder()
                .build()
                .responseEntity();
    }

    /**
     * Get benchmark results
     */
    @GetMapping("/results")
    public ResponseEntity<List<BenchmarkResultDTO>> getResults() {
        List<BenchmarkResultDTO> results = benchmarkService.getBenchmarkHistory();
        return ResponseEntity.ok(results);
    }

    /**
     * Get specific benchmark result
     */
    @GetMapping("/results/{id}")
    public ResponseEntity<BenchmarkResultDTO> getResult(@PathVariable String id) {
        List<BenchmarkResultDTO> results = benchmarkService.getBenchmarkHistory();
        return results.stream()
                .filter(r -> r.getBenchmarkName().equals(id))
                .findFirst()
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Quick benchmark (pgvector only)
     */
    @PostMapping("/quick")
    public ResponseEntity<Map<String, Object>> quickBenchmark(
            @RequestParam(defaultValue = "100") int vectors) {
        
        log.info("Running quick benchmark with {} vectors", vectors);
        
        return benchmarkService.runBenchmark("pgvector", vectors)
                .thenApply(result -> Map.<String, Object>of(
                        "benchmarkName", result.getBenchmarkName(),
                        "avgLatencyMs", result.getAvgLatencyMs(),
                        "p95LatencyMs", result.getP95LatencyMs(),
                        "status", result.getStatus()
                ))
                .join()
                .responseEntity();
    }
}