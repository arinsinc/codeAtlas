package com.codeatlas.api;

import java.util.Map;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.http.MediaType;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import reactor.core.publisher.Flux;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

/**
 * Phase 0 deliverable: a minimal streaming chat endpoint. RAG-aware Q&amp;A is layered
 * on in Phase 2.
 */
@RestController
@RequestMapping("/api/v1/chat")
public class ChatController {

    private final ChatClient chatClient;

    private final ObjectMapper objectMapper;

    public ChatController(ChatClient chatClient, ObjectMapper objectMapper) {
        this.chatClient = chatClient;
        this.objectMapper = objectMapper;
    }

    @PostMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ServerSentEvent<String>> stream(@RequestBody ChatStreamRequest request) {
        if (request.prompt() == null || request.prompt().isBlank()) {
            throw new IllegalArgumentException("prompt must not be blank");
        }

        Flux<ServerSentEvent<String>> tokens = chatClient.prompt()
                .user(request.prompt())
                .stream()
                .content()
                .map(this::tokenEvent);

        return tokens.concatWith(Flux.just(
                ServerSentEvent.<String>builder("{}").event("done").build()));
    }

    private ServerSentEvent<String> tokenEvent(String content) {
        try {
            String json = objectMapper.writeValueAsString(Map.of("content", content));
            return ServerSentEvent.<String>builder(json).event("token").build();
        }
        catch (JacksonException ex) {
            return ServerSentEvent.<String>builder("{}").event("token").build();
        }
    }

    public record ChatStreamRequest(String prompt) {
    }
}
