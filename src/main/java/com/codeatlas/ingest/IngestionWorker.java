package com.codeatlas.ingest;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import com.codeatlas.config.CodeAtlasProperties;
import com.codeatlas.docs.DocTypeDetector;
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

    private final DocTypeDetector docTypeDetector;

    public IngestionWorker(IngestionStateStore stateStore, RepositoryCrawler crawler,
            SimpleVectorStore vectorStore, CodeAtlasProperties properties, DocTypeDetector docTypeDetector) {
        this.stateStore = stateStore;
        this.crawler = crawler;
        this.vectorStore = vectorStore;
        this.properties = properties;
        this.docTypeDetector = docTypeDetector;
    }

    @Async("ingestionExecutor")
    public void run(String jobId, IngestRequest request) {
        IngestionJob job = stateStore.get(jobId).orElse(null);
        if (job == null) {
            log.warn("Ingestion job {} not found; aborting", jobId);
            return;
        }

        try {
            Path root = Path.of(request.source().location());
            List<SourceFile> files = crawler.crawl(root);

            List<String> previousIds = stateStore.latestCompletedDocumentIds();
            List<String> changedPaths = request.changedPaths();

            // Incremental re-ingestion: only replace chunks for the changed paths.
            List<String> retainedIds = new ArrayList<>(previousIds);
            if (!changedPaths.isEmpty()) {
                Set<String> staleIds = new HashSet<>();
                for (String id : previousIds) {
                    if (matchesChangedPath(filePathFromId(id), changedPaths)) {
                        staleIds.add(id);
                    }
                }
                if (!staleIds.isEmpty()) {
                    vectorStore.delete(new ArrayList<>(staleIds));
                }
                retainedIds.removeIf(staleIds::contains);
                files = files.stream()
                        .filter(file -> matchesChangedPath(file.relativePath(), changedPaths))
                        .toList();
            }
            else if (!previousIds.isEmpty()) {
                // Full re-ingestion: clear the previous index before writing a fresh one.
                vectorStore.delete(previousIds);
                retainedIds = new ArrayList<>();
            }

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
                    metadata.put("docType", docTypeDetector.detect(file.relativePath()));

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

            List<String> mergedIds = new ArrayList<>(retainedIds);
            mergedIds.addAll(indexedIds);

            job.setFilesProcessed(files.size());
            job.setChunksIndexed(documents.size());
            job.setIndexedDocumentIds(mergedIds);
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

    /**
     * Extracts the repository-relative file path from a document id of the form
     * {@code {relativePath}#L{start}-L{end}}.
     */
    private String filePathFromId(String id) {
        int marker = id.lastIndexOf('#');
        return marker < 0 ? id : id.substring(0, marker);
    }

    /**
     * Returns true when {@code filePath} is equal to, or nested under, any of the
     * given changed paths. A changed path may identify a single file or a directory.
     */
    private boolean matchesChangedPath(String filePath, List<String> changedPaths) {
        String normalized = filePath.replace('\\', '/');
        for (String raw : changedPaths) {
            String changed = raw.replace('\\', '/');
            if (changed.startsWith("./")) {
                changed = changed.substring(2);
            }
            while (changed.length() > 1 && changed.endsWith("/")) {
                changed = changed.substring(0, changed.length() - 1);
            }
            if (normalized.equals(changed) || normalized.startsWith(changed + "/")) {
                return true;
            }
        }
        return false;
    }
}
