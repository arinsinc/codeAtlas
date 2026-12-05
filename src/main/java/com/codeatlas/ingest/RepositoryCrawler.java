package com.codeatlas.ingest;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileVisitOption;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Walks a local repository, skipping VCS/build/hidden directories and binary files,
 * and returns a sorted list of readable, decoded source files.
 */
public class RepositoryCrawler {

    private static final Set<String> BINARY_EXTENSIONS = Set.of(
            "png", "jpg", "jpeg", "gif", "bmp", "ico", "webp", "tiff", "avif",
            "pdf", "zip", "jar", "war", "ear", "class", "o", "a", "so", "dylib",
            "dll", "exe", "bin", "pyc", "pyo", "woff", "woff2", "ttf", "otf", "eot",
            "mp3", "mp4", "avi", "mov", "mkv", "webm", "wav", "flac", "ogg",
            "gz", "tgz", "tar", "bz2", "xz", "7z", "rar", "db", "sqlite",
            "wasm", "node", "snap", "lock-binary");

    private static final int BINARY_PROBE_BYTES = 8192;

    private final Set<String> excludedDirectories;

    private final long maxFileSizeBytes;

    public RepositoryCrawler(Set<String> excludedDirectories, long maxFileSizeBytes) {
        this.excludedDirectories = excludedDirectories;
        this.maxFileSizeBytes = maxFileSizeBytes;
    }

    public List<SourceFile> crawl(Path root) throws IOException {
        if (root == null || !Files.isDirectory(root)) {
            throw new IllegalArgumentException("Repository root is not a directory: " + root);
        }

        List<SourceFile> files = new ArrayList<>();
        try (Stream<Path> stream = Files.walk(root, FileVisitOption.FOLLOW_LINKS)) {
            stream.filter(Files::isRegularFile)
                    .filter(this::isIncluded)
                    .forEach(path -> readFile(root, path, files));
        }
        files.sort(Comparator.comparing(SourceFile::relativePath));
        return files;
    }

    private boolean isIncluded(Path path) {
        for (Path component : path) {
            if (component.getFileName() == null) {
                continue;
            }
            String name = component.getFileName().toString();
            if (excludedDirectories.contains(name) || name.startsWith(".")) {
                return false;
            }
        }
        if (hasBinaryExtension(path)) {
            return false;
        }
        try {
            return Files.size(path) <= maxFileSizeBytes;
        }
        catch (IOException ex) {
            return false;
        }
    }

    private void readFile(Path root, Path path, List<SourceFile> accumulator) {
        try {
            byte[] bytes = Files.readAllBytes(path);
            if (looksBinary(bytes)) {
                return;
            }
            String content = new String(bytes, StandardCharsets.UTF_8);
            String relative = root.relativize(path).toString().replace('\\', '/');
            accumulator.add(new SourceFile(relative, LanguageDetector.detect(relative), content));
        }
        catch (IOException ignored) {
            // Unreadable files are simply skipped.
        }
    }

    private boolean hasBinaryExtension(Path path) {
        String name = path.getFileName().toString().toLowerCase();
        int dot = name.lastIndexOf('.');
        if (dot < 0 || dot == name.length() - 1) {
            return false;
        }
        return BINARY_EXTENSIONS.contains(name.substring(dot + 1));
    }

    private boolean looksBinary(byte[] bytes) {
        int limit = Math.min(bytes.length, BINARY_PROBE_BYTES);
        for (int i = 0; i < limit; i++) {
            if (bytes[i] == 0) {
                return true;
            }
        }
        return false;
    }

    /**
     * A decoded source file ready for chunking and indexing.
     *
     * @param relativePath repository-relative path using forward slashes
     * @param language     detected language label
     * @param content      decoded text content
     */
    public record SourceFile(String relativePath, String language, String content) {
    }
}
