package com.codeatlas.api;

import java.util.Map;

import org.springframework.http.MediaType;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import reactor.core.publisher.Flux;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import com.codeatlas.assistant.AssistantService;
import com.codeatlas.assistant.dto.ChatAnswer;
import com.codeatlas.assistant.dto.ChatRequest;

/**
 * Repository Q&amp;A endpoints (Phase 2/3): non-streaming JSON answers and streaming SSE.
 */
@RestController
@RequestMapping("/api/v1/chat")
public class ChatController {

    private final AssistantService assistantService;

    private final ObjectMapper objectMapper;

    public ChatController(AssistantService assistantService, ObjectMapper objectMapper) {
        this.assistantService = assistantService;
        this.objectMapper = objectMapper;
    }

    @PostMapping
    public ChatAnswer chat(@RequestBody ChatRequest request) {
        return assistantService.answer(request);
    }

    @PostMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ServerSentEvent<String>> stream(@RequestBody ChatRequest request) {
        AssistantService.RagStream stream = assistantService.stream(request);

        Flux<ServerSentEvent<String>> tokens = stream.tokens()
                .map(this::tokenEvent);

        Flux<ServerSentEvent<String>> sources = Flux.just(
                ServerSentEvent.<String>builder(writeJson(Map.of("sources", stream.sources())))
                        .event("sources")
                        .build());

        Flux<ServerSentEvent<String>> done = Flux.just(
                ServerSentEvent.<String>builder(writeJson(Map.of("conversationId", stream.conversationId())))
                        .event("done")
                        .build());

        return tokens.concatWith(sources).concatWith(done);
    }

    private ServerSentEvent<String> tokenEvent(String content) {
        return ServerSentEvent.<String>builder(writeJson(Map.of("content", content)))
                .event("token")
                .build();
    }

    private String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        }
        catch (JacksonException ex) {
            return "{}";
        }
    }
}
