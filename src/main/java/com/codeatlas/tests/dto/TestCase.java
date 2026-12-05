package com.codeatlas.tests.dto;

import java.util.List;

/**
 * A single proposed test case.
 *
 * @param name       short, descriptive test name
 * @param scenario   the input/state being exercised
 * @param mocks      collaborators to stub/mock (or empty)
 * @param assertions expected outcomes to assert
 */
public record TestCase(String name, String scenario, List<String> mocks, List<String> assertions) {
}
