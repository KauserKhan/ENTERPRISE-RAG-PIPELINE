package com.enterprise.rag;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Enterprise RAG Pipeline Application
 * 
 * Production-grade distributed data pipeline for Retrieval-Augmented Generation
 * featuring hybrid search (dense vector + BM25 re-ranking)
 */
@SpringBootApplication
@EnableAsync
@EnableScheduling
public class RagPipelineApplication {

    public static void main(String[] args) {
        SpringApplication.run(RagPipelineApplication.class, args);
    }
}