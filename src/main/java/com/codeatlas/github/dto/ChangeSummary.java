package com.codeatlas.github.dto;

/**
 * A one-line description of what changed for a single file/area.
 *
 * @param path    repository-relative file path (or area label)
 * @param summary short description of the change
 */
public record ChangeSummary(String path, String summary) {
}
