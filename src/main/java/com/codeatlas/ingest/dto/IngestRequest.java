package com.codeatlas.ingest.dto;

/**
 * Request body for {@code POST /api/v1/ingest}.
 */
public record IngestRequest(IngestSource source, Boolean includeDocs, IngestionOptions options) {

    public IngestRequest {
        if (source == null) {
            throw new IllegalArgumentException("source is required");
        }
        if (includeDocs == null) {
            includeDocs = true;
        }
        if (options == null) {
            options = new IngestionOptions(null, null);
        }
    }
}
