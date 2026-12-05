package com.codeatlas.api;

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
        String chatProvider = environment.getProperty("spring.ai.model.chat", "unconfigured");
        String embeddingProvider = environment.getProperty("spring.ai.model.embedding", "unconfigured");
        return new ModelsResponse(
                environment.getProperty("spring.application.name", "codeatlas"),
                chatProvider,
                embeddingProvider,
                resolveModel(chatProvider, "chat"),
                resolveModel(embeddingProvider, "embedding"));
    }

    /**
     * Resolves the concrete model name for a provider + modality (for example
     * {@code spring.ai.ollama.chat.model}), falling back to the configured model
     * name when the provider is unknown or disabled.
     */
    private String resolveModel(String provider, String modality) {
        if (provider == null || provider.isBlank() || "none".equals(provider)) {
            return "unconfigured";
        }
        return environment.getProperty("spring.ai." + provider + "." + modality + ".model",
                "unconfigured");
    }

    public record ModelsResponse(String application, String chatProvider, String embeddingProvider,
            String chatModel, String embeddingModel) {
    }
}
