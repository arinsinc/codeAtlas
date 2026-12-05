package com.codeatlas.github.dto;

import java.util.List;

/**
 * Full response for {@code POST /api/v1/pull-requests/summarize}: deterministic PR
 * metadata and the raw changed-file list, plus either the model-produced structured
 * summary ({@code mode=summary}) or a generated Markdown description
 * ({@code mode=description}). Exactly one of {@code summary} / {@code description} is
 * populated.
 */
public record PullRequestBrief(
        String owner,
        String repo,
        int number,
        String title,
        String author,
        String state,
        String baseRef,
        String headRef,
        int additions,
        int deletions,
        List<ChangedFile> changedFiles,
        PullRequestSummary summary,
        String description) {
}
