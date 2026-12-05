package com.codeatlas.api;

import java.nio.file.Files;
import java.nio.file.Path;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.codeatlas.common.ResourceNotFoundException;
import com.codeatlas.ingest.IngestionService;
import com.codeatlas.ingest.dto.IngestRequest;
import com.codeatlas.ingest.dto.IngestResponse;
import com.codeatlas.ingest.dto.IngestionStatus;
import com.codeatlas.ingest.dto.IngestionStatusResponse;
import com.codeatlas.ingest.dto.SourceType;

/**
 * Phase 1 endpoints for triggering repository ingestion and polling job status.
 */
@RestController
@RequestMapping("/api/v1/ingest")
public class IngestionController {

    private final IngestionService ingestionService;

    public IngestionController(IngestionService ingestionService) {
        this.ingestionService = ingestionService;
    }

    @PostMapping
    public IngestResponse ingest(@RequestBody IngestRequest request) {
        if (request.source().type() != SourceType.LOCAL_PATH) {
            throw new IllegalArgumentException("only LOCAL_PATH source type is supported");
        }
        Path location = Path.of(request.source().location());
        if (!Files.isDirectory(location)) {
            throw new IllegalArgumentException("source.location is not an existing directory");
        }

        String jobId = ingestionService.start(request);
        return new IngestResponse(jobId, IngestionStatus.RUNNING.name());
    }

    @GetMapping("/status")
    public IngestionStatusResponse status(@RequestParam(required = false) String jobId) {
        return ingestionService.status(jobId).orElseThrow(() -> new ResourceNotFoundException(
                "REPO_NOT_INDEXED",
                jobId == null || jobId.isBlank()
                        ? "No ingestion has run yet"
                        : "Ingestion job '" + jobId + "' not found"));
    }
}
