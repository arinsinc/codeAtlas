package com.codeatlas.github;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

class DiffChunkerTest {

    private final DiffChunker chunker = new DiffChunker();

    @Test
    void returnsEmptyForBlankDiff() {
        assertThat(chunker.chunk(null, 100)).isEmpty();
        assertThat(chunker.chunk("", 100)).isEmpty();
        assertThat(chunker.chunk("   \n", 100)).isEmpty();
    }

    @Test
    void keepsSmallDiffAsSingleChunk() {
        String diff = "diff --git a/A.java b/A.java\n@@ -1,1 +1,1 @@\n-a\n+a\n";
        List<String> chunks = chunker.chunk(diff, 10_000);
        assertThat(chunks).hasSize(1);
        assertThat(chunks.get(0)).isEqualTo(diff);
    }

    @Test
    void packsMultipleFilesIntoChunksWithoutSplittingFiles() {
        String fileA = "diff --git a/A.java b/A.java\n@@ -1,1 +1,1 @@\n-a\n+a\n";
        String fileB = "diff --git a/B.java b/B.java\n@@ -1,1 +1,1 @@\n-b\n+b\n";
        String diff = fileA + fileB;

        // Budget fits exactly one file, forcing two chunks.
        List<String> chunks = chunker.chunk(diff, fileA.length());

        assertThat(chunks).hasSize(2);
        assertThat(chunks.get(0)).isEqualTo(fileA);
        assertThat(chunks.get(1)).isEqualTo(fileB);
    }

    @Test
    void hardSplitsOversizedFileAcrossChunks() {
        String diff = "diff --git a/Big.java b/Big.java\n"
                + "@@ -1,4 +1,4 @@\n"
                + "-1\n-2\n-3\n"
                + "+1\n+2\n+3\n";

        int budget = 40;
        List<String> chunks = chunker.chunk(diff, budget);

        assertThat(chunks).isNotEmpty();
        assertThat(chunks).allSatisfy(chunk -> assertThat(chunk.length()).isLessThanOrEqualTo(budget));
        // The combined content must still contain all original lines.
        String joined = String.join("", chunks);
        assertThat(joined).contains("-1", "+3", "diff --git a/Big.java b/Big.java");
    }

    @Test
    void respectsMinimumBudgetOfOne() {
        String diff = "diff --git a/A.java b/A.java\n-a\n+a\n";
        assertThat(chunker.chunk(diff, 0)).isNotEmpty();
    }
}
