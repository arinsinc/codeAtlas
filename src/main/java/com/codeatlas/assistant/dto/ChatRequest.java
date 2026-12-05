package com.codeatlas.assistant.dto;

import com.codeatlas.rag.dto.RetrievalFilters;

/**
 * Request body for {@code POST /api/v1/chat} and {@code POST /api/v1/chat/stream}.
 *
 * @param conversationId optional conversation id; a new one is created when omitted
 * @param question       the free-form question about the indexed repository
 * @param filters        optional retrieval filters
 */
public record ChatRequest(String conversationId, String question, RetrievalFilters filters) {

    public ChatRequest {
        if (question == null || question.isBlank()) {
            throw new IllegalArgumentException("question must not be blank");
        }
        if (filters == null) {
            filters = new RetrievalFilters(null, null, null, null);
        }
    }
}
