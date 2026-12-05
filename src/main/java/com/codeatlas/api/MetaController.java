package com.codeatlas.api;

import java.util.List;

import org.springframework.core.env.Environment;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Reports the configured model providers and health of the assistant.
 */
@RestController
@RequestMapping("/api/v1/meta")
public class MetaController {

    private final Environment environment;

    public MetaController(Environment environment) {
        this.environment = environment;
    }

    @GetMapping("/models")
    public ModelsResponse models() {
        return new ModelsResponse(
                environment.getProperty("spring.application.name", "codeatlas"),
                environment.getProperty("spring.ai.model.chat", "unconfigured"),
                environment.getProperty("spring.ai.model.embedding", "unconfigured"),
                List.of("ollama", "openai"));
    }

    public record ModelsResponse(String application, String chatModel, String embeddingModel,
            List<String> providers) {
    }
}
