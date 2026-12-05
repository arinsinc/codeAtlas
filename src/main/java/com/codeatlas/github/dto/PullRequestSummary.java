package com.codeatlas.github.dto;

import java.util.List;

/**
 * The model-produced structured summary of a pull request. Deserialized via a
 * {@code BeanOutputConverter}.
 *
 * @param summary          concise overview of the PR
 * @param changes          per-file/area change summaries
 * @param risks            review risks identified from the diff
 * @param testSuggestions  suggested tests/verification steps a reviewer should run
 */
public record PullRequestSummary(String summary, List<ChangeSummary> changes, List<Risk> risks,
        List<String> testSuggestions) {
}
