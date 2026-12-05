package com.codeatlas.assistant.dto;

/**
 * A citation for one retrieved source chunk.
 */
public record Source(String filePath, int startLine, int endLine, double score) {
}
