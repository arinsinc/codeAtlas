package com.codeatlas.github.dto;

import java.util.List;

/**
 * Full response for {@code POST /api/v1/pull-requests/summarize}: deterministic PR
 * metadata and the raw changed-file list, plus the model-produced structured summary.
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
        PullRequestSummary summary) {
}
