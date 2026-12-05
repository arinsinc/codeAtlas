package com.codeatlas.tests.dto;

import java.util.List;

/**
 * Typed result of test generation, deserialized from the model via a
 * {@code BeanOutputConverter}.
 *
 * @param framework    detected (or overridden) test framework/style label
 * @param targetClass  fully-qualified class under test
 * @param targetMethod method under test (or empty for class-level tests)
 * @param cases        proposed test cases (happy path, edge case, error path)
 * @param code         generated test source code
 */
public record TestPlan(String framework, String targetClass, String targetMethod, List<TestCase> cases,
        String code) {
}
