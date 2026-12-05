package com.codeatlas.assistant;

import java.util.List;

import org.springframework.stereotype.Component;

import com.codeatlas.rag.dto.RetrievedChunk;

/**
 * Builds the system prompt that grounds answers in retrieved code excerpts, with
 * {@code [n]} citation markers the model can reference inline.
 */
@Component
public class RagPromptBuilder {

    public String build(String systemPrompt, List<RetrievedChunk> chunks) {
        StringBuilder prompt = new StringBuilder(systemPrompt == null ? "" : systemPrompt);
        prompt.append("\n\n")
                .append("Answer the user's question using ONLY the code excerpts provided below.\n")
                .append("- Cite each claim with the [n] marker of the supporting excerpt.\n")
                .append("- If the excerpts do not contain enough evidence, respond with exactly: ")
                .append("\"I don't see that in the codebase.\"\n")
                .append("- Do not invent code, file paths, or behavior.\n");

        if (chunks == null || chunks.isEmpty()) {
            prompt.append("\nCODE CONTEXT:\n(no relevant code excerpts found)\n");
            return prompt.toString();
        }

        prompt.append("\nCODE CONTEXT:\n");
        int index = 1;
        for (RetrievedChunk chunk : chunks) {
            prompt.append('[').append(index++).append("] ")
                    .append(chunk.filePath())
                    .append(" (lines ").append(chunk.startLine()).append('-').append(chunk.endLine()).append("):\n")
                    .append("\"\"\"\n").append(chunk.text()).append("\n\"\"\"\n\n");
        }
        return prompt.toString();
    }
}
