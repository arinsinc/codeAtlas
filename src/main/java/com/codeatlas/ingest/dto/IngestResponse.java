package com.codeatlas.ingest.dto;

/**
 * Immediate acknowledgement returned by {@code POST /api/v1/ingest}.
 */
public record IngestResponse(String jobId, String status) {
}
