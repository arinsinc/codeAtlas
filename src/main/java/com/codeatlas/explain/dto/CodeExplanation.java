package com.codeatlas.explain.dto;

import com.codeatlas.common.CodeTarget;

/**
 * Non-streaming code explanation result.
 *
 * @param conversationId conversation the explanation belongs to
 * @param target         the target that was explained
 * @param depth          the depth that was requested
 * @param explanation    grounded, free-form explanation text
 */
public record CodeExplanation(String conversationId, CodeTarget target, ExplanationDepth depth,
        String explanation) {
}
