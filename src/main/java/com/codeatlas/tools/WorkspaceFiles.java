package com.codeatlas.tools;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.springframework.stereotype.Component;

import com.codeatlas.config.CodeAtlasProperties;

/**
 * Resolves and reads files inside the configured workspace root. All tool-provided
 * paths are resolved against this root and constrained to it, so the read-only tools
 * cannot escape the workspace (sandboxing).
 */
@Component
public class WorkspaceFiles {

    private final Path root;

    public WorkspaceFiles(CodeAtlasProperties properties) {
        this.root = Path.of(properties.getWorkspace().getRoot()).toAbsolutePath().normalize();
    }

    public Path root() {
        return root;
    }

    /**
     * Resolves a workspace-relative path (or {@code "."}/{@code ""} for the root) and
     * rejects any path that escapes the workspace root.
     */
    public Path resolve(String relativePath) {
        if (relativePath == null || relativePath.isBlank()) {
            return root;
        }
        Path resolved = root.resolve(relativePath).normalize();
        if (!resolved.startsWith(root)) {
            throw new IllegalArgumentException("Path escapes the workspace root: " + relativePath);
        }
        return resolved;
    }

    public List<String> readAllLines(Path file) throws IOException {
        return Files.readAllLines(file, StandardCharsets.UTF_8);
    }
}
