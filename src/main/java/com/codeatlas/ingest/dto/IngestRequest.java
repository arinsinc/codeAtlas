package com.codeatlas.ingest.dto;

import java.util.List;

/**
 * Request body for {@code POST /api/v1/ingest}.
 */
public record IngestRequest(IngestSource source, Boolean includeDocs, IngestionOptions options,
        List<String> changedPaths) {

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
        if (changedPaths == null) {
            changedPaths = List.of();
        }
        changedPaths = changedPaths.stream()
                .filter(path -> path != null && !path.isBlank())
                .toList();
    }
}
