package com.codeatlas.ingest.chunking;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;

import org.junit.jupiter.api.Test;

class LineAwareTokenTextSplitterTest {

    @Test
    void splitsBlankInputIntoEmptyList() {
        LineAwareTokenTextSplitter splitter = new LineAwareTokenTextSplitter(100, 10);

        assertThat(splitter.split(null)).isEmpty();
        assertThat(splitter.split("")).isEmpty();
        assertThat(splitter.split("   \n  \n")).isEmpty();
    }

    @Test
    void returnsSingleChunkForSmallInput() {
        String content = "public class A {\n    int x = 1;\n}";
        LineAwareTokenTextSplitter splitter = new LineAwareTokenTextSplitter(1000, 100);

        List<Chunk> chunks = splitter.split(content);

        assertThat(chunks).hasSize(1);
        assertThat(chunks.get(0).text()).isEqualTo(content);
        assertThat(chunks.get(0).startLine()).isEqualTo(1);
        assertThat(chunks.get(0).endLine()).isEqualTo(3);
    }

    @Test
    void splitsLargeInputIntoOverlappingLineAwareChunks() {
        int totalLines = 150;
        String content = buildLines(totalLines);
        LineAwareTokenTextSplitter splitter = new LineAwareTokenTextSplitter(60, 15);

        List<Chunk> chunks = splitter.split(content);

        assertThat(chunks.size()).isGreaterThan(1);
        assertThat(chunks.get(0).startLine()).isEqualTo(1);
        assertThat(chunks.get(chunks.size() - 1).endLine()).isEqualTo(totalLines);

        boolean sawOverlap = false;
        for (int i = 0; i < chunks.size(); i++) {
            Chunk chunk = chunks.get(i);
            assertThat(lineCount(chunk.text()))
                    .as("chunk %d line range consistency", i)
                    .isEqualTo(chunk.endLine() - chunk.startLine() + 1);

            if (i > 0) {
                Chunk previous = chunks.get(i - 1);
                assertThat(chunk.startLine())
                        .as("no gaps between consecutive chunks")
                        .isLessThanOrEqualTo(previous.endLine() + 1);
                assertThat(chunk.startLine()).isGreaterThan(previous.startLine());
                assertThat(chunk.endLine()).isGreaterThan(previous.endLine());
                if (chunk.startLine() <= previous.endLine()) {
                    sawOverlap = true;
                }
            }
        }
        assertThat(sawOverlap).as("overlap should occur between at least one pair").isTrue();
    }

    @Test
    void producesContiguousChunksWhenOverlapIsZero() {
        String content = buildLines(200);
        LineAwareTokenTextSplitter splitter = new LineAwareTokenTextSplitter(60, 0);

        List<Chunk> chunks = splitter.split(content);

        assertThat(chunks.size()).isGreaterThan(1);
        for (int i = 1; i < chunks.size(); i++) {
            assertThat(chunks.get(i).startLine()).isEqualTo(chunks.get(i - 1).endLine() + 1);
        }
    }

    @Test
    void rejectsInvalidChunkParameters() {
        assertThatThrownBy(() -> new LineAwareTokenTextSplitter(0, 0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new LineAwareTokenTextSplitter(10, 10))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new LineAwareTokenTextSplitter(10, -1))
                .isInstanceOf(IllegalArgumentException.class);
    }

    private static String buildLines(int count) {
        StringBuilder sb = new StringBuilder();
        for (int i = 1; i <= count; i++) {
            if (i > 1) {
                sb.append('\n');
            }
            sb.append("this is a source line number ").append(i).append(" with some words");
        }
        return sb.toString();
    }

    private static int lineCount(String text) {
        return text.split("\\R", -1).length;
    }
}
