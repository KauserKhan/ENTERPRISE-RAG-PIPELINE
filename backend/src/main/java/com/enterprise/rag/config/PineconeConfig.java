package com.enterprise.rag.config;

import io.pinecone.PineconeClient;
import io.pinecone.PineconeConnection;
import io.pinecone.proto.CreateIndexRequest;
import io.pinecone.proto.IndexMetadata;
import io.pinecone.proto.Vector;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.HashMap;
import java.util.Map;

/**
 * Pinecone Configuration
 * Manages cloud vector database connection and index operations
 */
@Configuration
public class PineconeConfig {

    @Value("${pinecone.api-key}")
    private String apiKey;

    @Value("${pinecone.environment:us-east-1}")
    private String environment;

    @Value("${pinecone.index-name:rag-enterprise-index}")
    private String indexName;

    @Value("${pinecone.cloud:aws}")
    private String cloud;

    @Value("${pinecone.dimension:1536}")
    private int dimension;

    @Value("${pinecone.metric:cosine}")
    private String metric;

    @Bean
    public PineconeClient pineconeClient() {
        return new PineconeClient(apiKey);
    }

    @Bean
    public PineconeConnection pineconeConnection(PineconeClient pineconeClient) {
        return pineconeClient.getConnection(indexName);
    }

    public String getIndexName() {
        return indexName;
    }

    public int getDimension() {
        return dimension;
    }

    public String getMetric() {
        return metric;
    }

    public String getCloud() {
        return cloud;
    }

    public String getEnvironment() {
        return environment;
    }

    /**
     * Create index specification for Pinecone
     */
    public CreateIndexRequest createIndexRequest() {
        return CreateIndexRequest.newBuilder()
                .setMetadataConfig(IndexMetadata.newBuilder()
                        .putAllMetadata(new HashMap<String, String>() {{
                            put("documentId", "string");
                            put("chunkIndex", "int");
                            put("text", "string");
                        }})
                        .build())
                .setMetric(io.pinecone.proto.Metric.valueOf(metric.toUpperCase()))
                .build();
    }
}