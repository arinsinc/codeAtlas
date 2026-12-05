package com.codeatlas.ingest.dto;

/**
 * Identifies what to ingest. Only {@link SourceType#LOCAL_PATH} is supported in Phase 1.
 */
public record IngestSource(SourceType type, String location) {

    public IngestSource {
        if (location == null || location.isBlank()) {
            throw new IllegalArgumentException("source.location is required");
        }
    }
}
