package com.codeatlas.docs.dto;

/**
 * A retrieved documentation chunk with its citation metadata.
 *
 * @param filePath  repository-relative file path
 * @param startLine 1-based inclusive start line
 * @param endLine   1-based inclusive end line
 * @param language  detected language label
 * @param docType   documentation type label (never {@code CODE})
 * @param score     cosine similarity score from the vector store
 * @param text      raw chunk text
 */
public record DocChunk(String filePath, int startLine, int endLine, String language, String docType,
        double score, String text) {
}
