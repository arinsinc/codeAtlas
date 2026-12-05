package com.codeatlas.explain;

import org.springframework.stereotype.Component;

import com.codeatlas.common.CodeTarget;
import com.codeatlas.explain.dto.ExplanationDepth;

/**
 * Builds the system and user prompts for the code-explanation feature. The system
 * prompt instructs the model to read the actual, current files via tools and to shape
 * its answer according to the requested depth.
 */
@Component
public class ExplanationPromptBuilder {

    public String buildSystem(String systemPrompt, ExplanationDepth depth) {
        StringBuilder prompt = new StringBuilder(systemPrompt == null ? "" : systemPrompt);
        prompt.append("\n\n")
                .append("You explain code in a developer's workspace. Use the provided read-only tools ")
                .append("(readFile, listDirectory, searchCode, getFileHistory) to inspect the exact, ")
                .append("current file contents before explaining. Do not guess or rely on memory; ")
                .append("read the relevant files first.\n")
                .append("\nRequested depth: ").append(depth.name().toLowerCase()).append(".\n");

        switch (depth) {
            case OVERVIEW -> prompt.append(
                    "Give a concise, high-level overview: what the target is, its responsibility, "
                            + "and where it sits in the codebase.\n");
            case DETAILED -> prompt.append(
                    "Explain in detail using these sections: Purpose, Inputs / Outputs, Key Logic, "
                            + "Dependencies, and Notable Risks. Cite file paths and line ranges for every claim.\n");
            case TRACE -> prompt.append(
                    "Follow the call graph end-to-end across files: start at the entry point and trace "
                            + "the flow through each callee in execution order. Cite the file and line of every hop.\n");
        }

        prompt.append("If a file or symbol is not found, say so clearly and suggest what to try next. ")
                .append("Keep the explanation grounded only in files you actually read.\n");
        return prompt.toString();
    }

    public String buildUser(CodeTarget target) {
        StringBuilder prompt = new StringBuilder("Explain the following target");
        if (target.type() != null) {
            prompt.append(" (type ").append(target.type().name().toLowerCase()).append(')');
        }
        if (target.path() != null && !target.path().isBlank()) {
            prompt.append("\nPath: ").append(target.path());
        }
        if (target.symbol() != null && !target.symbol().isBlank()) {
            prompt.append("\nSymbol: ").append(target.symbol());
        }
        if (target.description() != null && !target.description().isBlank()) {
            prompt.append("\nDescription: ").append(target.description());
        }
        prompt.append('\n');
        return prompt.toString();
    }
}
