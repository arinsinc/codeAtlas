package com.codeatlas.github.dto;

/**
 * The two modes of PR summarization.
 */
public enum SummarizeMode {
    /** Produce a structured, reviewer-ready summary of the pull request. */
    SUMMARY,

    /** Produce a plain Markdown pull request description based on the diff. */
    DESCRIPTION
}
