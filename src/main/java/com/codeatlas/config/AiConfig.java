package com.codeatlas.config;

import java.nio.file.Files;
import java.nio.file.Path;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.codeatlas.github.GitHubTools;
import com.codeatlas.ingest.RepositoryCrawler;
import com.codeatlas.tools.CodebaseTools;

/**
 * Wires the Spring AI building blocks used by Phase 0 and Phase 1.
 */
@Configuration
public class AiConfig {

    private static final Logger log = LoggerFactory.getLogger(AiConfig.class);

    @Bean
    public ChatMemory chatMemory(CodeAtlasProperties properties) {
        return MessageWindowChatMemory.builder()
                .maxMessages(properties.getMemory().getMaxMessages())
                .build();
    }

    @Bean
    public MessageChatMemoryAdvisor messageChatMemoryAdvisor(ChatMemory chatMemory) {
        return MessageChatMemoryAdvisor.builder(chatMemory).build();
    }

    @Bean
    public ChatClient chatClient(ChatModel chatModel, CodeAtlasProperties properties,
            MessageChatMemoryAdvisor memoryAdvisor, CodebaseTools codebaseTools,
            GitHubTools githubTools) {
        return ChatClient.builder(chatModel)
                .defaultSystem(properties.getSystemPrompt())
                .defaultAdvisors(memoryAdvisor)
                .defaultTools(codebaseTools, githubTools)
                .build();
    }

    @Bean
    public SimpleVectorStore vectorStore(EmbeddingModel embeddingModel, CodeAtlasProperties properties) {
        SimpleVectorStore store = SimpleVectorStore.builder(embeddingModel).build();

        Path path = Path.of(properties.getVectorStore().getPath());
        if (Files.exists(path)) {
            try {
                store.load(path.toFile());
                log.info("Loaded existing vector store from {}", path);
            }
            catch (Exception ex) {
                log.warn("Could not load vector store from {}: {}", path, ex.getMessage());
            }
        }
        return store;
    }

    @Bean
    public RepositoryCrawler repositoryCrawler(CodeAtlasProperties properties) {
        return new RepositoryCrawler(
                properties.getIngestion().getExcludedDirectories(),
                properties.getIngestion().getMaxFileSizeBytes());
    }
}
