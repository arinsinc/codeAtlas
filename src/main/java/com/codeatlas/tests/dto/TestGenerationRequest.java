package com.codeatlas.tests.dto;

import com.codeatlas.common.CodeTarget;

/**
 * Request body for {@code POST /api/v1/tests/generate}.
 *
 * @param target           the class/method to draft tests for
 * @param frameworkOverride optional explicit style (e.g. {@code JUnit 5 + Mockito});
 *                          when omitted, the project's existing tests are inspected
 */
public record TestGenerationRequest(CodeTarget target, String frameworkOverride) {

    public TestGenerationRequest {
        if (target == null) {
            throw new IllegalArgumentException("target is required");
        }
    }
}
