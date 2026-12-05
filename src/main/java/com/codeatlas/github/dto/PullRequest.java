package com.codeatlas.github.dto;

/**
 * The subset of a GitHub pull request that matters for summarization.
 *
 * @param owner        repository owner (login)
 * @param repo         repository name
 * @param number       pull request number
 * @param title        PR title
 * @param body         PR description body
 * @param author       author login
 * @param state        {@code open}, {@code closed}, or {@code merged}
 * @param baseRef      target branch ref (e.g. {@code main})
 * @param headRef      source branch ref
 * @param additions    total lines added
 * @param deletions    total lines removed
 * @param changedFiles number of files changed
 */
public record PullRequest(
        String owner,
        String repo,
        int number,
        String title,
        String body,
        String author,
        String state,
        String baseRef,
        String headRef,
        int additions,
        int deletions,
        int changedFiles) {
}
