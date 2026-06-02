package com.enterprise.rag.config;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.openai.OpenAiEmbeddingModel;
import org.springframework.ai.openai.OpenAiApi;
import org.springframework.ai.openai.api.ResponseEmbedding;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Spring AI Configuration
 * Configures OpenAI API and embedding models
 */
@Configuration
public class SpringAIConfig {

    @Value("${spring.ai.openai.api-key}")
    private String openaiApiKey;

    @Value("${spring.ai.openai.embedding.model:text-embedding-3}")
    private String embeddingModel;

    @Value("${spring.ai.openai.embedding.dimensions:1536}")
    private int embeddingDimensions;

    @Bean
    public OpenAiApi openAiApi() {
        return new OpenAiApi(openaiApiKey);
    }

    @Bean
    public EmbeddingModel embeddingModel(OpenAiApi openAiApi) {
        return new OpenAiEmbeddingModel(openAiApi, embeddingModel, embeddingDimensions);
    }

    @Bean
    public ChatClient chatClient(org.springframework.ai.chat.client.ChatClient.Builder builder) {
        return builder
                .defaultSystem("You are a helpful AI assistant with access to a RAG knowledge base. "
                        + "Use the provided context to answer questions accurately. "
                        + "If the context doesn't contain the answer, say you don't know.")
                .build();
    }
}