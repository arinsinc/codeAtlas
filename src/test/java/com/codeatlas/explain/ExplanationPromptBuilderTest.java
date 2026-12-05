package com.codeatlas.explain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import com.codeatlas.common.CodeTarget;
import com.codeatlas.common.TargetType;
import com.codeatlas.explain.dto.ExplanationDepth;

class ExplanationPromptBuilderTest {

    private final ExplanationPromptBuilder builder = new ExplanationPromptBuilder();

    @Test
    void includesTargetDetailsInUserPrompt() {
        CodeTarget target = new CodeTarget(TargetType.METHOD, "src/main/java/A.java", "checkout", null);

        String prompt = builder.buildUser(target);

        assertThat(prompt).contains("type method");
        assertThat(prompt).contains("Path: src/main/java/A.java");
        assertThat(prompt).contains("Symbol: checkout");
    }

    @Test
    void distinguishesDepths() {
        assertThat(builder.buildSystem(null, ExplanationDepth.OVERVIEW)).contains("high-level overview");
        assertThat(builder.buildSystem(null, ExplanationDepth.DETAILED)).contains("Purpose, Inputs / Outputs");
        assertThat(builder.buildSystem(null, ExplanationDepth.TRACE)).contains("call graph");
    }

    @Test
    void instructsModelToUseTools() {
        assertThat(builder.buildSystem("You are codeAtlas.", ExplanationDepth.DETAILED))
                .contains("readFile, listDirectory, searchCode, getFileHistory");
    }
}
