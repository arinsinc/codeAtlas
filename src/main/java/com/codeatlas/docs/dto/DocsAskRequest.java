package com.codeatlas.docs.dto;

/**
 * Request body for {@code POST /api/v1/docs/ask}.
 *
 * @param conversationId optional conversation id; a new one is created when omitted
 * @param question       the free-form question about the documentation
 * @param filters        optional retrieval filters (doc types, top-k, similarity threshold)
 */
public record DocsAskRequest(String conversationId, String question, DocsRetrievalFilters filters) {

    public DocsAskRequest {
        if (question == null || question.isBlank()) {
            throw new IllegalArgumentException("question must not be blank");
        }
        if (filters == null) {
            filters = new DocsRetrievalFilters(null, null, null);
        }
    }
}
