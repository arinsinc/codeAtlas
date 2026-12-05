package com.codeatlas.ingest.chunking;

import java.util.ArrayList;
import java.util.List;

import com.knuddels.jtokkit.Encodings;
import com.knuddels.jtokkit.api.Encoding;
import com.knuddels.jtokkit.api.EncodingType;

/**
 * Token-aware chunker that splits text into overlapping chunks while tracking the
 * original line numbers.
 *
 * <p>It mirrors the token/overlap semantics of Spring AI's {@code TokenTextSplitter}
 * (using the same CL100K_BASE tokenizer), but additionally preserves {@code startLine}
 * and {@code endLine} metadata, which Spring AI's splitter does not provide. Chunks are
 * built by accumulating whole lines until the token budget is exhausted; the next chunk
 * re-includes the trailing lines of the previous one up to the overlap budget.</p>
 */
public class LineAwareTokenTextSplitter {

    private final Encoding encoding;

    private final int chunkSize;

    private final int chunkOverlap;

    public LineAwareTokenTextSplitter(int chunkSize, int chunkOverlap) {
        this(Encodings.newDefaultEncodingRegistry().getEncoding(EncodingType.CL100K_BASE),
                chunkSize, chunkOverlap);
    }

    public LineAwareTokenTextSplitter(Encoding encoding, int chunkSize, int chunkOverlap) {
        if (chunkSize <= 0) {
            throw new IllegalArgumentException("chunkSize must be > 0");
        }
        if (chunkOverlap < 0 || chunkOverlap >= chunkSize) {
            throw new IllegalArgumentException("chunkOverlap must be >= 0 and < chunkSize");
        }
        this.encoding = encoding;
        this.chunkSize = chunkSize;
        this.chunkOverlap = chunkOverlap;
    }

    public List<Chunk> split(String content) {
        if (content == null || content.isBlank()) {
            return List.of();
        }

        String[] lines = content.split("\\R");
        List<Line> numberedLines = new ArrayList<>(lines.length);
        for (int i = 0; i < lines.length; i++) {
            numberedLines.add(new Line(i + 1, lines[i]));
        }
        return chunk(numberedLines);
    }

    private List<Chunk> chunk(List<Line> lines) {
        List<Chunk> chunks = new ArrayList<>();
        List<Line> current = new ArrayList<>();
        int currentTokens = 0;

        for (Line line : lines) {
            int lineTokens = encoding.countTokens(line.text());

            if (!current.isEmpty() && currentTokens + lineTokens > chunkSize) {
                chunks.add(toChunk(current));
                current = overlapOf(current);
                currentTokens = sumTokens(current);

                // Guard against pathological overlap: drop leading overlap lines until
                // the incoming line fits, so every emitted chunk stays within budget.
                while (!current.isEmpty() && currentTokens + lineTokens > chunkSize) {
                    Line removed = current.remove(0);
                    currentTokens -= encoding.countTokens(removed.text());
                }
            }

            current.add(line);
            currentTokens += lineTokens;
        }

        if (!current.isEmpty()) {
            chunks.add(toChunk(current));
        }
        return chunks;
    }

    private List<Line> overlapOf(List<Line> chunk) {
        if (chunkOverlap == 0) {
            return new ArrayList<>();
        }
        List<Line> overlap = new ArrayList<>();
        int tokens = 0;
        for (int i = chunk.size() - 1; i >= 0; i--) {
            Line line = chunk.get(i);
            int lineTokens = encoding.countTokens(line.text());
            if (tokens + lineTokens > chunkOverlap) {
                break;
            }
            overlap.add(0, line);
            tokens += lineTokens;
        }
        return overlap;
    }

    private int sumTokens(List<Line> lines) {
        int tokens = 0;
        for (Line line : lines) {
            tokens += encoding.countTokens(line.text());
        }
        return tokens;
    }

    private Chunk toChunk(List<Line> lines) {
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < lines.size(); i++) {
            if (i > 0) {
                text.append('\n');
            }
            text.append(lines.get(i).text());
        }
        return new Chunk(text.toString(), lines.get(0).number(), lines.get(lines.size() - 1).number());
    }

    private record Line(int number, String text) {
    }
}
