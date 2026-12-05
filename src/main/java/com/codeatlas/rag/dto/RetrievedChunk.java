package com.codeatlas.rag.dto;

/**
 * A retrieved chunk with the citation metadata needed to build a grounded answer.
 *
 * @param filePath  repository-relative file path
 * @param startLine 1-based inclusive start line
 * @param endLine   1-based inclusive end line
 * @param language  detected language label
 * @param score     cosine similarity score from the vector store
 * @param text      raw chunk text
 */
public record RetrievedChunk(String filePath, int startLine, int endLine, String language, double score,
        String text) {
}
