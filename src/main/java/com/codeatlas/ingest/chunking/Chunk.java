package com.codeatlas.ingest.chunking;

/**
 * A contiguous slice of a source file, annotated with the 1-based inclusive line
 * range it covers. Stored as document metadata so answers can cite exact locations.
 *
 * @param text      the chunk text
 * @param startLine first line number (1-based, inclusive)
 * @param endLine   last line number (1-based, inclusive)
 */
public record Chunk(String text, int startLine, int endLine) {
}
