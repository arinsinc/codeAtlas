package com.codeatlas.assistant;

import java.util.List;
import java.util.UUID;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.metadata.Usage;
import org.springframework.stereotype.Service;

import reactor.core.publisher.Flux;

import com.codeatlas.assistant.dto.ChatAnswer;
import com.codeatlas.assistant.dto.ChatRequest;
import com.codeatlas.assistant.dto.ChatUsage;
import com.codeatlas.assistant.dto.Source;
import com.codeatlas.config.CodeAtlasProperties;
import com.codeatlas.rag.RetrievalService;
import com.codeatlas.rag.dto.RetrievedChunk;

/**
 * Orchestrates grounded Q&amp;A: retrieve chunks, build a citation-aware system prompt,
 * and route through the chat client with per-request conversation memory.
 */
@Service
public class AssistantService {

    private final ChatClient chatClient;

    private final RetrievalService retrievalService;

    private final RagPromptBuilder promptBuilder;

    private final CodeAtlasProperties properties;

    public AssistantService(ChatClient chatClient, RetrievalService retrievalService,
            RagPromptBuilder promptBuilder, CodeAtlasProperties properties) {
        this.chatClient = chatClient;
        this.retrievalService = retrievalService;
        this.promptBuilder = promptBuilder;
        this.properties = properties;
    }

    public ChatAnswer answer(ChatRequest request) {
        String conversationId = resolveConversationId(request.conversationId());
        List<RetrievedChunk> chunks = retrievalService.search(request.question(), request.filters());

        ChatResponse response = chatClient.prompt()
                .system(promptBuilder.build(properties.getSystemPrompt(), chunks))
                .user(request.question())
                .advisors(spec -> spec.param(ChatMemory.CONVERSATION_ID, conversationId))
                .call()
                .chatResponse();

        String text = response.getResult() != null && response.getResult().getOutput() != null
                ? response.getResult().getOutput().getText()
                : "";
        return new ChatAnswer(conversationId, text, toSources(chunks),
                toUsage(response.getMetadata() != null ? response.getMetadata().getUsage() : null));
    }

    public RagStream stream(ChatRequest request) {
        String conversationId = resolveConversationId(request.conversationId());
        List<RetrievedChunk> chunks = retrievalService.search(request.question(), request.filters());

        Flux<String> tokens = chatClient.prompt()
                .system(promptBuilder.build(properties.getSystemPrompt(), chunks))
                .user(request.question())
                .advisors(spec -> spec.param(ChatMemory.CONVERSATION_ID, conversationId))
                .stream()
                .content();

        return new RagStream(conversationId, toSources(chunks), tokens);
    }

    private String resolveConversationId(String requested) {
        if (requested != null && !requested.isBlank()) {
            return requested;
        }
        return "conv_" + UUID.randomUUID().toString().replace("-", "").substring(0, 8);
    }

    private List<Source> toSources(List<RetrievedChunk> chunks) {
        return chunks.stream()
                .map(chunk -> new Source(chunk.filePath(), chunk.startLine(), chunk.endLine(), chunk.score()))
                .toList();
    }

    private ChatUsage toUsage(Usage usage) {
        if (usage == null) {
            return ChatUsage.empty();
        }
        return new ChatUsage(usage.getPromptTokens(), usage.getCompletionTokens(), usage.getTotalTokens());
    }

    /**
     * Result of a streaming Q&amp;A request, ready to be rendered as SSE events.
     */
    public record RagStream(String conversationId, List<Source> sources, Flux<String> tokens) {
    }
}
