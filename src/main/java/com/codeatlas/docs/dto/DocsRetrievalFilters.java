package com.codeatlas.docs.dto;

import java.util.List;

import com.codeatlas.docs.DocType;

/**
 * Optional filters for a documentation retrieval query. {@code null} values fall back
 * to application defaults.
 *
 * @param docTypes            doc-type labels to constrain results to; when omitted,
 *                            all documentation types are searched
 * @param topK                maximum number of chunks to return
 * @param similarityThreshold minimum similarity score (0.0 = accept all)
 */
public record DocsRetrievalFilters(List<String> docTypes, Integer topK, Double similarityThreshold) {

    public DocsRetrievalFilters {
        if (docTypes == null) {
            docTypes = List.of();
        }
        docTypes = docTypes.stream().filter(type -> type != null && !type.isBlank()).toList();
        for (String type : docTypes) {
            if (!DocType.isDocLabel(type)) {
                throw new IllegalArgumentException("unknown docType: " + type);
            }
        }
        if (topK != null && topK <= 0) {
            throw new IllegalArgumentException("topK must be > 0");
        }
        if (similarityThreshold != null && (similarityThreshold < 0.0 || similarityThreshold > 1.0)) {
            throw new IllegalArgumentException("similarityThreshold must be between 0.0 and 1.0");
        }
    }
}
