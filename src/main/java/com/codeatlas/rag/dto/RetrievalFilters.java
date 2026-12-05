package com.codeatlas.rag.dto;

import java.util.List;

/**
 * Optional filters for a retrieval query. {@code null} values fall back to
 * application defaults.
 *
 * @param paths               path prefixes to constrain results to (matched as
 *                            {@code filePath == path || filePath.startsWith(path + "/")})
 * @param languages           exact language labels to constrain results to
 * @param topK                maximum number of chunks to return
 * @param similarityThreshold minimum similarity score (0.0 = accept all)
 */
public record RetrievalFilters(List<String> paths, List<String> languages, Integer topK,
        Double similarityThreshold) {

    public RetrievalFilters {
        if (topK != null && topK <= 0) {
            throw new IllegalArgumentException("topK must be > 0");
        }
        if (similarityThreshold != null && (similarityThreshold < 0.0 || similarityThreshold > 1.0)) {
            throw new IllegalArgumentException("similarityThreshold must be between 0.0 and 1.0");
        }
    }
}
