package com.codeatlas.github;

import java.util.List;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import com.codeatlas.github.dto.ChangedFile;
import com.codeatlas.github.dto.PullRequest;

/**
 * Read-only GitHub tools the model can call to inspect a live pull request: its
 * metadata, its changed files, and its raw diff. All methods are idempotent reads.
 */
@Component
public class GitHubTools {

    private static final int MAX_DIFF_CHARS = 40_000;

    private final GitHubClient client;

    public GitHubTools(GitHubClient client) {
        this.client = client;
    }

    @Tool(description = "Get metadata for a GitHub pull request (title, description, author, "
            + "branch refs, and change statistics).")
    public String getPullRequest(
            @ToolParam(description = "Repository owner/login, e.g. spring-projects") String owner,
            @ToolParam(description = "Repository name, e.g. spring-ai") String repo,
            @ToolParam(description = "Pull request number") int number) {
        try {
            PullRequest pr = client.getPullRequest(owner, repo, number);
            return "Pull request #" + pr.number() + " in " + pr.owner() + "/" + pr.repo() + "\n"
                    + "Title: " + pr.title() + "\n"
                    + "Author: " + pr.author() + "\n"
                    + "State: " + pr.state() + "\n"
                    + "Base: " + pr.baseRef() + ", Head: " + pr.headRef() + "\n"
                    + "Changes: +" + pr.additions() + " -" + pr.deletions()
                    + " across " + pr.changedFiles() + " files\n"
                    + "Description:\n" + abbreviate(pr.body(), 4_000);
        }
        catch (RuntimeException ex) {
            return "Unable to fetch pull request: " + ex.getMessage();
        }
    }

    @Tool(description = "List the files changed by a GitHub pull request, with their status and "
            + "additions/deletions.")
    public String getChangedFiles(
            @ToolParam(description = "Repository owner/login") String owner,
            @ToolParam(description = "Repository name") String repo,
            @ToolParam(description = "Pull request number") int number) {
        try {
            List<ChangedFile> files = client.getChangedFiles(owner, repo, number);
            if (files.isEmpty()) {
                return "No changed files found for pull request #" + number + " in " + owner + "/" + repo + ".";
            }
            StringBuilder sb = new StringBuilder("Changed files (").append(files.size()).append("):\n");
            for (ChangedFile file : files) {
                sb.append("- ").append(file.filename())
                        .append(" [").append(file.status()).append("] ")
                        .append('+').append(file.additions()).append(" -").append(file.deletions())
                        .append('\n');
            }
            return sb.toString();
        }
        catch (RuntimeException ex) {
            return "Unable to fetch changed files: " + ex.getMessage();
        }
    }

    @Tool(description = "Get the raw unified diff of a GitHub pull request.")
    public String getDiff(
            @ToolParam(description = "Repository owner/login") String owner,
            @ToolParam(description = "Repository name") String repo,
            @ToolParam(description = "Pull request number") int number) {
        try {
            String diff = client.getDiff(owner, repo, number);
            if (diff == null || diff.isBlank()) {
                return "No diff available for pull request #" + number + " in " + owner + "/" + repo + ".";
            }
            return abbreviate(diff, MAX_DIFF_CHARS);
        }
        catch (RuntimeException ex) {
            return "Unable to fetch diff: " + ex.getMessage();
        }
    }

    private String abbreviate(String text, int maxChars) {
        if (text == null || text.length() <= maxChars) {
            return text == null ? "" : text;
        }
        return text.substring(0, maxChars) + "\n... (truncated)";
    }
}
