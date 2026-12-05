package com.codeatlas.ingest;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.codeatlas.config.CodeAtlasProperties;
import com.codeatlas.ingest.dto.IngestionStatus;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

/**
 * Persists ingestion job state to a JSON file so that job history and the set of
 * indexed document ids survive restarts, enabling safe re-ingestion.
 */
@Component
public class IngestionStateStore {

    private static final Logger log = LoggerFactory.getLogger(IngestionStateStore.class);

    private final ObjectMapper objectMapper;

    private final Path statePath;

    private final Map<String, IngestionJob> jobs = new ConcurrentHashMap<>();

    public IngestionStateStore(ObjectMapper objectMapper, CodeAtlasProperties properties) {
        this.objectMapper = objectMapper;
        this.statePath = Path.of(properties.getIngestion().getStatePath());
        load();
    }

    public synchronized void put(IngestionJob job) {
        jobs.put(job.getJobId(), job);
        persist();
    }

    public Optional<IngestionJob> get(String jobId) {
        return Optional.ofNullable(jobs.get(jobId));
    }

    public List<IngestionJob> getAll() {
        return jobs.values().stream()
                .sorted(Comparator.comparing(IngestionJob::getStartedAt,
                        Comparator.nullsFirst(Comparator.naturalOrder())).reversed())
                .toList();
    }

    /**
     * Returns the ids of the most recent completed job, so a re-ingestion can clear
     * the previous index before writing a fresh one.
     */
    public List<String> latestCompletedDocumentIds() {
        return jobs.values().stream()
                .filter(job -> job.getStatus() == IngestionStatus.COMPLETED)
                .filter(job -> job.getStartedAt() != null)
                .sorted(Comparator.comparing(IngestionJob::getStartedAt).reversed())
                .map(IngestionJob::getIndexedDocumentIds)
                .filter(ids -> ids != null)
                .findFirst()
                .orElse(List.of());
    }

    private void load() {
        if (!Files.exists(statePath)) {
            return;
        }
        try {
            IngestionJob[] stored = objectMapper.readValue(statePath.toFile(), IngestionJob[].class);
            for (IngestionJob job : stored) {
                jobs.put(job.getJobId(), job);
            }
        }
        catch (JacksonException ex) {
            log.warn("Could not load ingestion state from {}: {}", statePath, ex.getMessage());
        }
    }

    private void persist() {
        try {
            Path parent = statePath.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            objectMapper.writeValue(statePath.toFile(), new ArrayList<>(jobs.values()));
        }
        catch (IOException | JacksonException ex) {
            log.warn("Could not persist ingestion state to {}: {}", statePath, ex.getMessage());
        }
    }
}
