package com.codeatlas.explain.dto;

import com.codeatlas.common.CodeTarget;

/**
 * Request body for {@code POST /api/v1/explain} and {@code POST /api/v1/explain/stream}.
 *
 * @param conversationId optional conversation id; a new one is created when omitted
 * @param target         the file, class, method, or flow to explain
 * @param depth          {@code overview}, {@code detailed}, or {@code trace}
 */
public record ExplainRequest(String conversationId, CodeTarget target, ExplanationDepth depth) {

    public ExplainRequest {
        if (target == null) {
            throw new IllegalArgumentException("target is required");
        }
        if (depth == null) {
            depth = ExplanationDepth.DETAILED;
        }
    }
}
