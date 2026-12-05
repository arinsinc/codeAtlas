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

import com.codeatlas.explain.ExplanationService;
import com.codeatlas.explain.dto.CodeExplanation;
import com.codeatlas.explain.dto.ExplainRequest;

/**
 * Code-explanation endpoints (Phase 4): non-streaming JSON and streaming SSE.
 */
@RestController
@RequestMapping("/api/v1/explain")
public class ExplanationController {

    private final ExplanationService explanationService;

    private final ObjectMapper objectMapper;

    public ExplanationController(ExplanationService explanationService, ObjectMapper objectMapper) {
        this.explanationService = explanationService;
        this.objectMapper = objectMapper;
    }

    @PostMapping
    public CodeExplanation explain(@RequestBody ExplainRequest request) {
        return explanationService.explain(request);
    }

    @PostMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ServerSentEvent<String>> stream(@RequestBody ExplainRequest request) {
        ExplanationService.ExplanationStream stream = explanationService.stream(request);

        Flux<ServerSentEvent<String>> tokens = stream.tokens().map(this::tokenEvent);

        Flux<ServerSentEvent<String>> done = Flux.just(
                ServerSentEvent.<String>builder(writeJson(Map.of("conversationId", stream.conversationId())))
                        .event("done")
                        .build());

        return tokens.concatWith(done);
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
