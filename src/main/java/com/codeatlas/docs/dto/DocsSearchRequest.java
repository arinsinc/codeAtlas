package com.codeatlas.docs.dto;

/**
 * Request body for {@code POST /api/v1/docs/search}.
 *
 * @param query   the semantic search query
 * @param filters optional retrieval filters (doc types, top-k, similarity threshold)
 */
public record DocsSearchRequest(String query, DocsRetrievalFilters filters) {

    public DocsSearchRequest {
        if (query == null || query.isBlank()) {
            throw new IllegalArgumentException("query must not be blank");
        }
        if (filters == null) {
            filters = new DocsRetrievalFilters(null, null, null);
        }
    }
}
