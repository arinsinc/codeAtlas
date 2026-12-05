package com.codeatlas.ingest;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import com.codeatlas.config.CodeAtlasProperties;
import com.codeatlas.ingest.RepositoryCrawler.SourceFile;
import com.codeatlas.ingest.chunking.Chunk;
import com.codeatlas.ingest.chunking.LineAwareTokenTextSplitter;
import com.codeatlas.ingest.dto.IngestRequest;
import com.codeatlas.ingest.dto.IngestionStatus;

/**
 * Runs the actual ingestion work on the {@code ingestionExecutor} thread pool.
 */
@Component
public class IngestionWorker {

    private static final Logger log = LoggerFactory.getLogger(IngestionWorker.class);

    private final IngestionStateStore stateStore;

    private final RepositoryCrawler crawler;

    private final SimpleVectorStore vectorStore;

    private final CodeAtlasProperties properties;

    public IngestionWorker(IngestionStateStore stateStore, RepositoryCrawler crawler,
            SimpleVectorStore vectorStore, CodeAtlasProperties properties) {
        this.stateStore = stateStore;
        this.crawler = crawler;
        this.vectorStore = vectorStore;
        this.properties = properties;
    }

    @Async("ingestionExecutor")
    public void run(String jobId, IngestRequest request) {
        IngestionJob job = stateStore.get(jobId).orElse(null);
        if (job == null) {
            log.warn("Ingestion job {} not found; aborting", jobId);
            return;
        }

        try {
            // Re-ingestion: clear the previous index before writing a fresh one.
            List<String> previousIds = stateStore.latestCompletedDocumentIds();
            if (!previousIds.isEmpty()) {
                vectorStore.delete(previousIds);
            }

            Path root = Path.of(request.source().location());
            List<SourceFile> files = crawler.crawl(root);

            LineAwareTokenTextSplitter splitter =
                    new LineAwareTokenTextSplitter(job.getChunkSize(), job.getChunkOverlap());

            List<Document> documents = new ArrayList<>();
            List<String> indexedIds = new ArrayList<>();
            for (SourceFile file : files) {
                for (Chunk chunk : splitter.split(file.content())) {
                    String id = file.relativePath() + "#L" + chunk.startLine() + "-L" + chunk.endLine();
                    Map<String, Object> metadata = new HashMap<>();
                    metadata.put("filePath", file.relativePath());
                    metadata.put("language", file.language());
                    metadata.put("startLine", chunk.startLine());
                    metadata.put("endLine", chunk.endLine());

                    documents.add(Document.builder()
                            .id(id)
                            .text(chunk.text())
                            .metadata(metadata)
                            .build());
                    indexedIds.add(id);
                }
            }

            if (!documents.isEmpty()) {
                vectorStore.add(documents);
            }

            Path vectorPath = Path.of(properties.getVectorStore().getPath());
            if (vectorPath.getParent() != null) {
                Files.createDirectories(vectorPath.getParent());
            }
            vectorStore.save(vectorPath.toFile());

            job.setFilesProcessed(files.size());
            job.setChunksIndexed(documents.size());
            job.setIndexedDocumentIds(indexedIds);
            job.setStatus(IngestionStatus.COMPLETED);
            job.setCompletedAt(Instant.now());
        }
        catch (Exception ex) {
            log.error("Ingestion job {} failed", jobId, ex);
            job.setStatus(IngestionStatus.FAILED);
            job.setError(ex.getMessage());
            job.setCompletedAt(Instant.now());
        }
        stateStore.put(job);
    }
}
