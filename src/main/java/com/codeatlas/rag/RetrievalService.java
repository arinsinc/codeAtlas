package com.codeatlas.rag;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.Filter;
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder;
import org.springframework.stereotype.Service;

import com.codeatlas.config.CodeAtlasProperties;
import com.codeatlas.rag.dto.RetrievalFilters;
import com.codeatlas.rag.dto.RetrievedChunk;

/**
 * Embeds a user query (via the {@link VectorStore}) and runs a filtered similarity
 * search, mapping the results to citation-ready chunks.
 */
@Service
public class RetrievalService {

    /** Over-fetch factor used when path prefixes require post-filtering. */
    private static final int PATH_FILTER_FETCH_FACTOR = 3;

    private static final int MAX_FETCH = 100;

    private final VectorStore vectorStore;

    private final CodeAtlasProperties properties;

    public RetrievalService(VectorStore vectorStore, CodeAtlasProperties properties) {
        this.vectorStore = vectorStore;
        this.properties = properties;
    }

    public List<RetrievedChunk> search(String query, RetrievalFilters filters) {
        if (query == null || query.isBlank()) {
            throw new IllegalArgumentException("query must not be blank");
        }

        int topK = resolveTopK(filters);
        double threshold = resolveThreshold(filters);
        boolean hasPaths = filters != null && filters.paths() != null && !filters.paths().isEmpty();

        // Path matching is a prefix operation that the filter DSL cannot express, so we
        // over-fetch and post-filter in-memory.
        int fetchK = hasPaths ? Math.min(topK * PATH_FILTER_FETCH_FACTOR, MAX_FETCH) : topK;

        SearchRequest.Builder request = SearchRequest.builder()
                .query(query)
                .topK(fetchK)
                .similarityThreshold(threshold);

        Filter.Expression languageFilter = buildLanguageFilter(filters);
        if (languageFilter != null) {
            request.filterExpression(languageFilter);
        }

        List<Document> documents = vectorStore.similaritySearch(request.build());
        if (hasPaths) {
            documents = filterByPath(documents, filters.paths());
        }

        List<RetrievedChunk> chunks = new ArrayList<>();
        for (Document document : documents) {
            chunks.add(toChunk(document));
            if (chunks.size() >= topK) {
                break;
            }
        }
        return chunks;
    }

    private int resolveTopK(RetrievalFilters filters) {
        return filters != null && filters.topK() != null
                ? filters.topK()
                : properties.getRag().getTopK();
    }

    private double resolveThreshold(RetrievalFilters filters) {
        return filters != null && filters.similarityThreshold() != null
                ? filters.similarityThreshold()
                : properties.getRag().getSimilarityThreshold();
    }

    private Filter.Expression buildLanguageFilter(RetrievalFilters filters) {
        if (filters == null || filters.languages() == null || filters.languages().isEmpty()) {
            return null;
        }
        return new FilterExpressionBuilder()
                .in("language", filters.languages().toArray())
                .build();
    }

    private List<Document> filterByPath(List<Document> documents, List<String> paths) {
        List<String> normalized = paths.stream()
                .map(this::normalizePath)
                .filter(path -> !path.isBlank())
                .toList();

        return documents.stream()
                .filter(document -> {
                    String filePath = normalizePath(asString(document.getMetadata().get("filePath")));
                    return normalized.stream()
                            .anyMatch(path -> filePath.equals(path) || filePath.startsWith(path + "/"));
                })
                .toList();
    }

    private String normalizePath(String path) {
        if (path == null) {
            return "";
        }
        String normalized = path.replace('\\', '/');
        while (normalized.startsWith("./")) {
            normalized = normalized.substring(2);
        }
        while (normalized.endsWith("/")) {
            normalized = normalized.substring(0, normalized.length() - 1);
        }
        return normalized;
    }

    private RetrievedChunk toChunk(Document document) {
        Map<String, Object> metadata = document.getMetadata();
        double score = document.getScore() != null ? document.getScore() : 0.0;
        return new RetrievedChunk(
                asString(metadata.get("filePath")),
                asInt(metadata.get("startLine")),
                asInt(metadata.get("endLine")),
                asString(metadata.get("language")),
                score,
                document.getText());
    }

    private String asString(Object value) {
        return value != null ? value.toString() : "";
    }

    private int asInt(Object value) {
        if (value instanceof Number number) {
            return number.intValue();
        }
        if (value instanceof String text) {
            try {
                return Integer.parseInt(text);
            }
            catch (NumberFormatException ignored) {
                return 0;
            }
        }
        return 0;
    }
}
