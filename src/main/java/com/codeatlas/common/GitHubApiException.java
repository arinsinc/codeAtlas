package com.codeatlas.common;

/**
 * Signals that a call to the GitHub REST API failed (network, auth, or rate-limit).
 * Carries the upstream HTTP status code when one was available.
 */
public class GitHubApiException extends RuntimeException {

    private final int status;

    public GitHubApiException(int status, String message) {
        super(message);
        this.status = status;
    }

    public GitHubApiException(String message) {
        this(0, message);
    }

    public int getStatus() {
        return status;
    }
}
