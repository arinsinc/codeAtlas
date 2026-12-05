# Feature 3 — Test Generation

## Summary

Draft unit and integration tests for a given class/method, consistent with the project's existing test
framework and style. Output is a typed `TestPlan` so it can be rendered, saved, or diffed reliably.

## User Stories

- As a developer, I want "draft tests for `PriceCalculator#applyDiscount`" to get runnable-looking JUnit tests.
- As a team lead, I want test suggestions that mirror our existing test conventions (JUnit 5, Mockito, etc.).
- As a developer, I want coverage hints (happy path, edge cases, exception paths).

## Functional Requirements

1. Accept a target symbol and detect the project's test framework/style (from existing tests, via tool calling).
2. Analyze the target's behavior (inputs, branches, dependencies) to enumerate test cases.
3. Return a structured `TestPlan` containing: framework, target, list of cases (name, scenario, mocks/stubs,
   assertions), and generated test code.
4. Allow style to be overridden explicitly (JUnit 5 + Mockito, TestNG, Spock, etc.).
5. Include edge-case and error-path suggestions, not only the happy path.

## Structured Output (Typed Result)

```json
{
  "framework": "JUnit 5 + Mockito",
  "targetClass": "com.example.PriceCalculator",
  "targetMethod": "applyDiscount",
  "cases": [
    { "name": "applies percentage discount", "scenario": "price=100, rate=0.2",
      "mocks": [], "assertions": ["result == 80"] },
    { "name": "rejects negative rate", "scenario": "rate=-0.1",
      "mocks": [], "assertions": ["throws IllegalArgumentException"] }
  ],
  "code": "import org.junit.jupiter.api.Test; ..."
}
```

## Spring AI Building Blocks

Chat model, prompt templates, **structured output** (`BeanOutputConverter` → `TestPlan` record),
tool calling (`listDirectory`, `readFile` to inspect target + existing tests).

## Edge Cases

- **Unparseable model output** → retry with corrective prompt; on repeated failure return raw text with a warning.
- **No existing tests to learn style from** → apply a sensible default (JUnit 5 + Mockito) and note the assumption.
- **Target too large / complex** → generate tests for public methods only, with a coverage note.

## Acceptance Criteria

- [ ] Returns a valid `TestPlan` (deserializes into the Java record) in ≥95% of runs.
- [ ] Generated code compiles when pasted into a project with matching framework (best-effort, verified in tests).
- [ ] At least one edge case and one error path are included per method.
- [ ] Style detection works when at least one existing test file is present.

> Note: "Draft" means the assistant *proposes* tests; a human still verifies and commits them. Autonomously
> writing production code is out of scope (see non-goals).
