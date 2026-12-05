package com.codeatlas.github.dto;

/**
 * A review risk surfaced by the summarizer.
 *
 * @param area        file/area the risk applies to
 * @param description what could go wrong
 * @param severity    {@code high}, {@code medium}, or {@code low}
 */
public record Risk(String area, String description, String severity) {
}
