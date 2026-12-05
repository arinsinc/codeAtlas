package com.codeatlas.ingest;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import com.codeatlas.ingest.dto.IngestionStatus;

/**
 * Mutable, JSON-persistable state for a single ingestion job.
 */
public class IngestionJob {

    private String jobId;

    private IngestionStatus status = IngestionStatus.PENDING;

    private String source;

    private int filesProcessed;

    private int chunksIndexed;

    private int chunkSize;

    private int chunkOverlap;

    private Instant startedAt;

    private Instant completedAt;

    private String error;

    private List<String> indexedDocumentIds = new ArrayList<>();

    public String getJobId() {
        return jobId;
    }

    public void setJobId(String jobId) {
        this.jobId = jobId;
    }

    public IngestionStatus getStatus() {
        return status;
    }

    public void setStatus(IngestionStatus status) {
        this.status = status;
    }

    public String getSource() {
        return source;
    }

    public void setSource(String source) {
        this.source = source;
    }

    public int getFilesProcessed() {
        return filesProcessed;
    }

    public void setFilesProcessed(int filesProcessed) {
        this.filesProcessed = filesProcessed;
    }

    public int getChunksIndexed() {
        return chunksIndexed;
    }

    public void setChunksIndexed(int chunksIndexed) {
        this.chunksIndexed = chunksIndexed;
    }

    public int getChunkSize() {
        return chunkSize;
    }

    public void setChunkSize(int chunkSize) {
        this.chunkSize = chunkSize;
    }

    public int getChunkOverlap() {
        return chunkOverlap;
    }

    public void setChunkOverlap(int chunkOverlap) {
        this.chunkOverlap = chunkOverlap;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public void setStartedAt(Instant startedAt) {
        this.startedAt = startedAt;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }

    public void setCompletedAt(Instant completedAt) {
        this.completedAt = completedAt;
    }

    public String getError() {
        return error;
    }

    public void setError(String error) {
        this.error = error;
    }

    public List<String> getIndexedDocumentIds() {
        return indexedDocumentIds;
    }

    public void setIndexedDocumentIds(List<String> indexedDocumentIds) {
        this.indexedDocumentIds = indexedDocumentIds;
    }
}
