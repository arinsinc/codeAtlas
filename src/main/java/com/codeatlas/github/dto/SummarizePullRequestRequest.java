package com.codeatlas.github.dto;

/**
 * Request body for {@code POST /api/v1/pull-requests/summarize}.
 *
 * @param owner      repository owner (login)
 * @param repo       repository name
 * @param pullNumber pull request number
 * @param mode       {@code summary} (default) or {@code description}
 * @param url        optional GitHub pull request URL; when present, {@code owner},
 *                   {@code repo}, and {@code pullNumber} may be omitted
 */
public record SummarizePullRequestRequest(String owner, String repo, Integer pullNumber,
        SummarizeMode mode, String url) {

    public SummarizePullRequestRequest {
        if (mode == null) {
            mode = SummarizeMode.SUMMARY;
        }

        boolean hasReference = owner != null && !owner.isBlank()
                && repo != null && !repo.isBlank()
                && pullNumber != null && pullNumber > 0;
        boolean hasUrl = url != null && !url.isBlank();
        if (!hasReference && !hasUrl) {
            throw new IllegalArgumentException(
                    "provide owner, repo, and pullNumber, or a pull request url");
        }
    }
}
