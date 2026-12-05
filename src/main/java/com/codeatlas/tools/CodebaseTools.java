package com.codeatlas.tools;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import com.codeatlas.ingest.RepositoryCrawler;
import com.codeatlas.ingest.RepositoryCrawler.SourceFile;

/**
 * Read-only tools the model can call to inspect the current workspace: read a file
 * (optionally a line range), list a directory, search code, and read git history.
 *
 * <p>Every tool resolves paths against the configured workspace root and never
 * mutates the filesystem; errors are returned as plain text so the model can react.</p>
 */
@Component
public class CodebaseTools {

    private static final int MAX_READ_LINES = 400;

    private static final int MAX_LIST_ENTRIES = 200;

    private static final int MAX_SEARCH_MATCHES = 30;

    private static final int MAX_HISTORY = 20;

    private final WorkspaceFiles workspaceFiles;

    private final RepositoryCrawler crawler;

    public CodebaseTools(WorkspaceFiles workspaceFiles, RepositoryCrawler crawler) {
        this.workspaceFiles = workspaceFiles;
        this.crawler = crawler;
    }

    @Tool(description = "Read the exact, current content of a file in the workspace. "
            + "Optionally narrow to a 1-based inclusive line range. Lines are numbered.")
    public String readFile(
            @ToolParam(description = "Workspace-relative file path, e.g. src/main/java/com/example/App.java") String path,
            @ToolParam(required = false, description = "Optional 1-based start line (inclusive)") Integer startLine,
            @ToolParam(required = false, description = "Optional 1-based end line (inclusive)") Integer endLine) {
        try {
            Path file = workspaceFiles.resolve(path);
            if (!Files.isRegularFile(file)) {
                return "File not found: " + path;
            }

            List<String> lines = workspaceFiles.readAllLines(file);
            int total = lines.size();
            if (total == 0) {
                return "File is empty: " + path;
            }

            int from = startLine == null ? 1 : Math.max(1, startLine);
            int to = endLine == null ? total : Math.min(total, endLine);
            if (from > to) {
                return "Invalid line range " + from + '-' + to + " for file with " + total + " lines: " + path;
            }

            boolean truncated = (to - from + 1) > MAX_READ_LINES;
            if (truncated) {
                to = from + MAX_READ_LINES - 1;
            }

            StringBuilder sb = new StringBuilder();
            sb.append("File: ").append(path)
                    .append(" (lines ").append(from).append('-').append(to)
                    .append(" of ").append(total).append(")\n");
            for (int i = from; i <= to; i++) {
                sb.append(i).append(": ").append(lines.get(i - 1)).append('\n');
            }
            if (truncated) {
                sb.append("... (truncated; call readFile again with a later startLine/endLine to read more)\n");
            }
            return sb.toString();
        }
        catch (IOException | IllegalArgumentException ex) {
            return "Error reading file '" + path + "': " + ex.getMessage();
        }
    }

    @Tool(description = "List the files and directories directly inside a workspace directory.")
    public String listDirectory(
            @ToolParam(description = "Workspace-relative directory path; empty or '.' for the workspace root") String path) {
        try {
            Path dir = workspaceFiles.resolve(path);
            if (!Files.isDirectory(dir)) {
                return "Directory not found: " + path;
            }

            List<Path> entries;
            try (var stream = Files.list(dir)) {
                entries = stream.sorted(Comparator.comparing(p -> p.getFileName().toString())).toList();
            }

            if (entries.isEmpty()) {
                return "Directory is empty: " + path;
            }

            StringBuilder sb = new StringBuilder("Directory: ").append(path == null || path.isBlank() ? "." : path).append('\n');
            int count = Math.min(entries.size(), MAX_LIST_ENTRIES);
            for (int i = 0; i < count; i++) {
                Path entry = entries.get(i);
                String type = Files.isDirectory(entry) ? "dir " : "file";
                sb.append("- ").append(type).append(' ').append(entry.getFileName()).append('\n');
            }
            if (entries.size() > MAX_LIST_ENTRIES) {
                sb.append("... (").append(entries.size() - MAX_LIST_ENTRIES).append(" more entries omitted)\n");
            }
            return sb.toString();
        }
        catch (IOException | IllegalArgumentException ex) {
            return "Error listing directory '" + path + "': " + ex.getMessage();
        }
    }

    @Tool(description = "Search workspace source files for a literal, case-insensitive query and return "
            + "matching file:line entries with the matching line text.")
    public String searchCode(
            @ToolParam(description = "Literal text to search for, e.g. a class, method, or identifier name") String query) {
        if (query == null || query.isBlank()) {
            return "Search query must not be blank.";
        }
        try {
            List<SourceFile> files = crawler.crawl(workspaceFiles.root());
            String needle = query.toLowerCase();
            List<String> matches = new ArrayList<>();

            for (SourceFile file : files) {
                if (matches.size() >= MAX_SEARCH_MATCHES) {
                    break;
                }
                String[] lines = file.content().split("\\R", -1);
                for (int i = 0; i < lines.length && matches.size() < MAX_SEARCH_MATCHES; i++) {
                    if (lines[i].toLowerCase().contains(needle)) {
                        matches.add(file.relativePath() + ':' + (i + 1) + ": " + trim(lines[i]));
                    }
                }
            }

            if (matches.isEmpty()) {
                return "No matches found for: " + query;
            }
            return "Search results for \"" + query + "\":\n" + String.join("\n", matches);
        }
        catch (IOException ex) {
            return "Error searching code: " + ex.getMessage();
        }
    }

    @Tool(description = "Get the recent git commit history for a file in the workspace.")
    public String getFileHistory(
            @ToolParam(description = "Workspace-relative file path") String path,
            @ToolParam(required = false, description = "Maximum number of commits to return (default 20)") Integer maxCount) {
        int count = maxCount == null ? MAX_HISTORY : Math.max(1, Math.min(maxCount, 200));
        try {
            Path root = workspaceFiles.root();
            ProcessBuilder builder = new ProcessBuilder(
                    "git", "-C", root.toString(), "log", "--oneline", "--follow",
                    "-n", String.valueOf(count), "--", path);
            Process process = builder.start();

            if (!process.waitFor(15, TimeUnit.SECONDS)) {
                process.destroyForcibly();
                return "git history timed out for: " + path;
            }

            String stdout = process.inputReader(StandardCharsets.UTF_8).lines()
                    .collect(Collectors.joining("\n"));
            String stderr = process.errorReader(StandardCharsets.UTF_8).lines()
                    .collect(Collectors.joining("\n"));

            if (process.exitValue() != 0) {
                String reason = stderr.isBlank() ? "git exited with code " + process.exitValue() : stderr.strip();
                return "git history unavailable for '" + path + "': " + reason;
            }
            if (stdout.isBlank()) {
                return "No git history found for: " + path;
            }
            return "Recent history for " + path + ":\n" + stdout;
        }
        catch (IOException ex) {
            return "Error retrieving git history for '" + path + "': " + ex.getMessage();
        }
        catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            return "Interrupted while retrieving git history for '" + path + "'";
        }
    }

    private String trim(String line) {
        String trimmed = line.trim();
        return trimmed.length() > 200 ? trimmed.substring(0, 200) + "..." : trimmed;
    }
}
