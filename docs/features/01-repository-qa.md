# Feature 1 — Repository Q&A

## Summary

Answer natural-language questions about the indexed repository with grounded, citable answers.
This is the flagship feature and the primary RAG use case.

## User Stories

- As a new developer, I want to ask "how does authentication work here?" and get an answer with file/line references.
- As a maintainer, I want to ask "which classes depend on `PaymentService`?" and get an accurate, sourced answer.
- As a developer, I want to ask follow-up questions that build on previous answers in the same conversation.

## Functional Requirements

1. Accept a free-form question plus an optional `conversationId`.
2. Retrieve the top-k most relevant chunks via embedding similarity search (with optional metadata filters).
3. Build a prompt from: system instructions + retrieved context (with citation markers) + conversation history + question.
4. Generate an answer **only** from provided context, and instruct the model to say "I don't see that in the codebase" when evidence is insufficient.
5. Return citations: `filePath`, `startLine`, `endLine`, and a short relevance score.
6. Support both non-streaming (`application/json`) and streaming (`text/event-stream`) responses.
7. Preserve multi-turn context via conversation memory keyed by `conversationId`.

## Inputs / Outputs

**Request (streaming):**
```json
{
  "conversationId": "conv_123",
  "question": "Where is the JWT token validated?",
  "filters": { "paths": ["src/main/java"], "languages": ["java"] }
}
```

**Response (non-streaming):**
```json
{
  "conversationId": "conv_123",
  "answer": "JWT validation is performed in `JwtAuthFilter` ...",
  "sources": [
    { "filePath": "src/main/java/com/example/security/JwtAuthFilter.java",
      "startLine": 42, "endLine": 61, "score": 0.91 }
  ],
  "usage": { "promptTokens": 1210, "completionTokens": 180 }
}
```

## Spring AI Building Blocks

RAG (`QuestionAnswerAdvisor`), embeddings, vector store, chat model, prompt templates, conversation memory,
streaming, tool calling (for `readFile` / `searchCode` follow-ups).

## Edge Cases

- **Question unrelated to repo** → model returns a no-evidence response instead of a generic answer.
- **Empty index** → return a clear "repository not indexed" guidance; do not fabricate.
- **Large context overflow** → top-k truncation + token budget management on retrieved chunks.
- **Ambiguous terms** → model asks a clarifying follow-up (memory preserved).

## Acceptance Criteria

- [ ] Answer cites at least one real file for questions whose answer exists in the index.
- [ ] Streaming emits tokens progressively and ends with a sources metadata event.
- [ ] Follow-up questions correctly reference earlier answers (memory works).
- [ ] Unanswerable questions produce an honest "not found" style response.
- [ ] Answers are reproducible for a fixed index + temperature 0.
