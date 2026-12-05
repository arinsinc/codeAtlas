package com.codeatlas.ingest.dto;

import java.time.Instant;

/**
 * Snapshot of an ingestion job returned by {@code GET /api/v1/ingest/status}.
 */
public record IngestionStatusResponse(
        String jobId,
        IngestionStatus status,
        String source,
        int filesProcessed,
        int chunksIndexed,
        Instant startedAt,
        Instant completedAt,
        String error) {
}
