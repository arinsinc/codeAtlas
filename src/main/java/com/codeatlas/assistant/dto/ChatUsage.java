package com.codeatlas.assistant.dto;

/**
 * Token usage reported by the provider. Values are {@code null} when unavailable
 * (for example, during streaming).
 */
public record ChatUsage(Integer promptTokens, Integer completionTokens, Integer totalTokens) {

    public static ChatUsage empty() {
        return new ChatUsage(null, null, null);
    }
}
