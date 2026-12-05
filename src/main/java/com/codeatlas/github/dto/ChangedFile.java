package com.codeatlas.github.dto;

/**
 * One file changed by a pull request.
 *
 * @param filename  repository-relative path
 * @param status    {@code added}, {@code modified}, {@code removed}, {@code renamed}, {@code copied}, or {@code changed}
 * @param additions lines added
 * @param deletions lines removed
 * @param changes   net lines changed
 * @param patch     unified diff for this file (may be empty for binary/renames)
 */
public record ChangedFile(String filename, String status, int additions, int deletions, int changes,
        String patch) {
}
