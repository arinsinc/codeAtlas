package com.codeatlas.github;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Component;

/**
 * Splits a unified diff into size-bounded chunks for map-reduce summarization.
 *
 * <p>File boundaries are preserved where possible: the diff is first split into
 * per-file hunks (starting at {@code diff --git}), then packed greedily into chunks.
 * A single file larger than the budget is hard-split by lines.</p>
 */
@Component
public class DiffChunker {

    private static final String FILE_MARKER = "diff --git ";

    public List<String> chunk(String diff, int maxChars) {
        if (diff == null || diff.isBlank()) {
            return List.of();
        }
        int budget = Math.max(1, maxChars);

        List<String> files = splitFiles(diff);
        List<String> chunks = new ArrayList<>();
        StringBuilder current = new StringBuilder();

        for (String file : files) {
            if (file.length() > budget) {
                flush(current, chunks);
                chunks.addAll(splitLong(file, budget));
                continue;
            }
            if (current.length() + file.length() > budget && current.length() > 0) {
                flush(current, chunks);
            }
            current.append(file);
        }
        flush(current, chunks);
        return chunks;
    }

    private List<String> splitFiles(String diff) {
        List<String> files = new ArrayList<>();
        for (String part : diff.split("(?m)(?=^" + java.util.regex.Pattern.quote(FILE_MARKER) + ")")) {
            if (!part.isBlank()) {
                files.add(part);
            }
        }
        return files;
    }

    private List<String> splitLong(String file, int budget) {
        List<String> chunks = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        for (String line : file.split("\\R", -1)) {
            String withNewline = line + System.lineSeparator();
            if (current.length() + withNewline.length() > budget && current.length() > 0) {
                chunks.add(current.toString());
                current.setLength(0);
            }
            current.append(withNewline);
        }
        if (current.length() > 0) {
            chunks.add(current.toString());
        }
        return chunks;
    }

    private void flush(StringBuilder current, List<String> chunks) {
        if (current.length() > 0) {
            chunks.add(current.toString());
            current.setLength(0);
        }
    }
}
