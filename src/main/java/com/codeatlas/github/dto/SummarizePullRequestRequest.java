package com.codeatlas.github.dto;

/**
 * Request body for {@code POST /api/v1/pull-requests/summarize}.
 *
 * @param owner  repository owner (login)
 * @param repo   repository name
 * @param number pull request number
 */
public record SummarizePullRequestRequest(String owner, String repo, Integer number) {

    public SummarizePullRequestRequest {
        if (owner == null || owner.isBlank()) {
            throw new IllegalArgumentException("owner is required");
        }
        if (repo == null || repo.isBlank()) {
            throw new IllegalArgumentException("repo is required");
        }
        if (number == null || number <= 0) {
            throw new IllegalArgumentException("number must be > 0");
        }
    }
}
