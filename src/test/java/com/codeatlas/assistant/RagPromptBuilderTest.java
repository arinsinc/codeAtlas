package com.codeatlas.assistant;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.codeatlas.rag.dto.RetrievedChunk;

class RagPromptBuilderTest {

    private final RagPromptBuilder builder = new RagPromptBuilder();

    @Test
    void includesContextWithCitationMarkersAndDirectives() {
        List<RetrievedChunk> chunks = List.of(
                new RetrievedChunk("src/main/java/A.java", 10, 12, "java", 0.9, "int a = 1;"));

        String prompt = builder.build("You are codeAtlas.", chunks);

        assertThat(prompt).contains("You are codeAtlas.");
        assertThat(prompt).contains("Answer the user's question using ONLY the code excerpts");
        assertThat(prompt).contains("I don't see that in the codebase.");
        assertThat(prompt).contains("[1] src/main/java/A.java (lines 10-12):");
        assertThat(prompt).contains("int a = 1;");
    }

    @Test
    void numbersMultipleChunksSequentially() {
        List<RetrievedChunk> chunks = List.of(
                new RetrievedChunk("A.java", 1, 2, "java", 0.9, "a"),
                new RetrievedChunk("B.java", 3, 4, "java", 0.8, "b"));

        String prompt = builder.build(null, chunks);

        assertThat(prompt).contains("[1] A.java");
        assertThat(prompt).contains("[2] B.java");
    }

    @Test
    void handlesEmptyChunksWithNoEvidenceNote() {
        String prompt = builder.build("You are codeAtlas.", List.of());

        assertThat(prompt).contains("(no relevant code excerpts found)");
        assertThat(prompt).doesNotContain("[1]");
    }
}
