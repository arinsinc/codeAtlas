# Feature 2 — Code Explanation

## Summary

Explain code at multiple levels — a file, a class, a method, or an end-to-end call flow — in plain,
developer-friendly language. Unlike Q&A, this is *targeted* explanation of a specific artifact the user names.

## User Stories

- As a developer, I want "explain `src/main/java/.../OrderService.java`" to get a structured overview.
- As a reviewer, I want a method-level explanation of `checkout()` including its dependencies and side effects.
- As a new joiner, I want an end-to-end trace of "what happens when a user places an order".

## Functional Requirements

1. Accept a target selector: a file path, a symbol (`Class#method`), or a natural-language flow description.
2. Use tool calling to read the exact, current file content (and relevant dependencies) rather than relying
   solely on the index.
3. Produce a structured explanation: purpose, inputs/outputs, key logic, dependencies, and notable risks.
4. Support three depths: `overview`, `detailed`, and `trace` (follows the call graph across files).
5. Stream the explanation via SSE.
6. Preserve context so users can ask "drill into line 45" next.

## Inputs / Outputs

**Request:**
```json
{
  "conversationId": "conv_456",
  "target": { "type": "METHOD", "path": "src/main/java/com/example/OrderService.java", "symbol": "checkout" },
  "depth": "detailed",
  "stream": true
}
```

**Response (structured segments):**
```json
{
  "conversationId": "conv_456",
  "sections": [
    { "heading": "Purpose", "text": "..." },
    { "heading": "Inputs / Outputs", "text": "..." },
    { "heading": "Key Logic", "text": "..." },
    { "heading": "Dependencies", "text": "..." }
  ],
  "referencedFiles": ["OrderService.java", "PaymentService.java"]
}
```

## Spring AI Building Blocks

Chat model, prompt templates, streaming, tool calling (`readFile`, `listDirectory`, `searchCode`),
conversation memory. Structured output is *optional* for the sectioned format.

## Edge Cases

- **File/symbol not found** → tool returns an error; model responds with a helpful "not found" message.
- **Very large file** → read in ranges via tools; summarize sections then compose.
- **Generated/vendored code** → mark as auto-generated and offer to skip.

## Acceptance Criteria

- [ ] Explanations are grounded in the actual file content fetched via tools.
- [ ] All three depths behave distinctly and correctly.
- [ ] `trace` depth follows calls across at least two files with correct ordering.
- [ ] Streaming delivers content incrementally.
- [ ] Follow-up "explain line N" works within the same conversation.
