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

import com.codeatlas.docs.DocsService;
import com.codeatlas.docs.dto.DocsAskRequest;

/**
 * Documentation Q&amp;A endpoint (Phase 7), streaming grounded answers as SSE.
 */
@RestController
@RequestMapping("/api/v1/docs")
public class DocsAskController {

    private final DocsService docsService;

    private final ObjectMapper objectMapper;

    public DocsAskController(DocsService docsService, ObjectMapper objectMapper) {
        this.docsService = docsService;
        this.objectMapper = objectMapper;
    }

    @PostMapping(value = "/ask", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ServerSentEvent<String>> ask(@RequestBody DocsAskRequest request) {
        DocsService.DocsAskStream stream = docsService.ask(request);

        Flux<ServerSentEvent<String>> tokens = stream.tokens().map(this::tokenEvent);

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
