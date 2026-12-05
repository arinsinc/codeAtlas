package com.codeatlas.ingest;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.codeatlas.config.CodeAtlasProperties;
import com.codeatlas.ingest.dto.IngestRequest;
import com.codeatlas.ingest.dto.IngestionStatus;
import com.codeatlas.ingest.dto.IngestionStatusResponse;

/**
 * Synchronous orchestration around ingestion: creates the job record, hands the work
 * to the async worker, and exposes job status.
 */
@Service
public class IngestionService {

    private final IngestionStateStore stateStore;

    private final IngestionWorker worker;

    private final CodeAtlasProperties properties;

    public IngestionService(IngestionStateStore stateStore, IngestionWorker worker,
            CodeAtlasProperties properties) {
        this.stateStore = stateStore;
        this.worker = worker;
        this.properties = properties;
    }

    public String start(IngestRequest request) {
        String jobId = "ing_" + UUID.randomUUID().toString().replace("-", "").substring(0, 8);

        IngestionJob job = new IngestionJob();
        job.setJobId(jobId);
        job.setStatus(IngestionStatus.RUNNING);
        job.setSource(request.source().location());
        job.setStartedAt(Instant.now());
        job.setChunkSize(resolveChunkSize(request));
        job.setChunkOverlap(resolveChunkOverlap(request));
        stateStore.put(job);

        worker.run(jobId, request);
        return jobId;
    }

    public Optional<IngestionStatusResponse> status(String jobId) {
        if (jobId != null && !jobId.isBlank()) {
            return stateStore.get(jobId).map(this::toResponse);
        }
        return stateStore.getAll().stream().findFirst().map(this::toResponse);
    }

    public int resolveChunkSize(IngestRequest request) {
        if (request.options() != null && request.options().chunkSize() != null) {
            return request.options().chunkSize();
        }
        return properties.getIngestion().getDefaultChunkSize();
    }

    public int resolveChunkOverlap(IngestRequest request) {
        if (request.options() != null && request.options().chunkOverlap() != null) {
            return request.options().chunkOverlap();
        }
        return properties.getIngestion().getDefaultChunkOverlap();
    }

    private IngestionStatusResponse toResponse(IngestionJob job) {
        return new IngestionStatusResponse(
                job.getJobId(),
                job.getStatus(),
                job.getSource(),
                job.getFilesProcessed(),
                job.getChunksIndexed(),
                job.getStartedAt(),
                job.getCompletedAt(),
                job.getError());
    }
}
