package com.codeatlas.ingest.dto;

/**
 * Optional per-job chunking overrides. {@code null} values fall back to application defaults.
 */
public record IngestionOptions(Integer chunkSize, Integer chunkOverlap) {

    public IngestionOptions {
        if (chunkSize != null && chunkSize <= 0) {
            throw new IllegalArgumentException("chunkSize must be > 0");
        }
        if (chunkOverlap != null && chunkOverlap < 0) {
            throw new IllegalArgumentException("chunkOverlap must be >= 0");
        }
        if (chunkSize != null && chunkOverlap != null && chunkOverlap >= chunkSize) {
            throw new IllegalArgumentException("chunkOverlap must be < chunkSize");
        }
    }
}
