package com.codeatlas.docs;

import java.util.List;

import org.springframework.stereotype.Component;

import com.codeatlas.docs.dto.DocChunk;

/**
 * Builds the system prompt that grounds documentation answers in retrieved excerpts,
 * with {@code [n]} citation markers the model can reference inline.
 */
@Component
public class DocsPromptBuilder {

    public String build(String systemPrompt, List<DocChunk> chunks) {
        StringBuilder prompt = new StringBuilder(systemPrompt == null ? "" : systemPrompt);
        prompt.append("\n\n")
                .append("Answer the user's question using ONLY the documentation excerpts provided below.\n")
                .append("- Cite each claim with the [n] marker of the supporting excerpt.\n")
                .append("- If the excerpts do not contain enough evidence, respond with exactly: ")
                .append("\"I don't see that in the documentation.\"\n")
                .append("- Do not invent facts, file paths, or behavior.\n");

        if (chunks == null || chunks.isEmpty()) {
            prompt.append("\nDOCUMENTATION CONTEXT:\n(no relevant documentation excerpts found)\n");
            return prompt.toString();
        }

        prompt.append("\nDOCUMENTATION CONTEXT:\n");
        int index = 1;
        for (DocChunk chunk : chunks) {
            prompt.append('[').append(index++).append("] ")
                    .append(chunk.filePath())
                    .append(" (lines ").append(chunk.startLine()).append('-').append(chunk.endLine()).append("):\n")
                    .append("\"\"\"\n").append(chunk.text()).append("\n\"\"\"\n\n");
        }
        return prompt.toString();
    }
}
