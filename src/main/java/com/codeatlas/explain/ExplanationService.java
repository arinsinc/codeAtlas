package com.codeatlas.explain;

import java.util.UUID;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.stereotype.Service;

import reactor.core.publisher.Flux;

import com.codeatlas.config.CodeAtlasProperties;
import com.codeatlas.explain.dto.CodeExplanation;
import com.codeatlas.explain.dto.ExplainRequest;
import com.codeatlas.tools.CodebaseTools;

/**
 * Orchestrates code explanation: routes the target through the chat client with the
 * read-only workspace tools registered and per-request conversation memory, so the
 * model can read exact file contents and follow-up questions retain context.
 */
@Service
public class ExplanationService {

    private final ChatClient chatClient;

    private final CodebaseTools codebaseTools;

    private final ExplanationPromptBuilder promptBuilder;

    private final CodeAtlasProperties properties;

    public ExplanationService(ChatClient chatClient, CodebaseTools codebaseTools,
            ExplanationPromptBuilder promptBuilder, CodeAtlasProperties properties) {
        this.chatClient = chatClient;
        this.codebaseTools = codebaseTools;
        this.promptBuilder = promptBuilder;
        this.properties = properties;
    }

    public CodeExplanation explain(ExplainRequest request) {
        String conversationId = resolveConversationId(request.conversationId());

        String explanation = chatClient.prompt()
                .system(promptBuilder.buildSystem(properties.getSystemPrompt(), request.depth()))
                .user(promptBuilder.buildUser(request.target()))
                .tools(codebaseTools)
                .advisors(spec -> spec.param(ChatMemory.CONVERSATION_ID, conversationId))
                .call()
                .content();

        return new CodeExplanation(conversationId, request.target(), request.depth(), explanation);
    }

    public ExplanationStream stream(ExplainRequest request) {
        String conversationId = resolveConversationId(request.conversationId());

        Flux<String> tokens = chatClient.prompt()
                .system(promptBuilder.buildSystem(properties.getSystemPrompt(), request.depth()))
                .user(promptBuilder.buildUser(request.target()))
                .tools(codebaseTools)
                .advisors(spec -> spec.param(ChatMemory.CONVERSATION_ID, conversationId))
                .stream()
                .content();

        return new ExplanationStream(conversationId, tokens);
    }

    private String resolveConversationId(String requested) {
        if (requested != null && !requested.isBlank()) {
            return requested;
        }
        return "conv_" + UUID.randomUUID().toString().replace("-", "").substring(0, 8);
    }

    /**
     * Result of a streaming explanation request, ready to be rendered as SSE events.
     */
    public record ExplanationStream(String conversationId, Flux<String> tokens) {
    }
}
