package com.codeatlas.assistant.dto;

import java.util.List;

/**
 * Non-streaming answer returned by {@code POST /api/v1/chat}.
 */
public record ChatAnswer(String conversationId, String answer, List<Source> sources, ChatUsage usage) {
}
