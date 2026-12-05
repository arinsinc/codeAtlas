# codeAtlas — Feature Tutorial

This tutorial walks through every implemented feature end-to-end with `curl` examples. It assumes
the application is running at `http://localhost:8080` (see the [README](../README.md) for build and
configuration instructions).

All AI features require a reachable model server (Ollama by default). The app still starts without
one — only AI endpoints will fail.

---

## 0. Check the server

```bash
# Health / configured models and providers
curl http://localhost:8080/api/v1/meta/models
```

```json
{
  "application": "codeatlas",
  "chatProvider": "ollama",
  "embeddingProvider": "ollama",
  "chatModel": "qwen2.5-coder:7b",
  "embeddingModel": "nomic-embed-text"
}
```

---

## 1. Index a repository

Every retrieval feature depends on an indexed repository. Ingestion embeds both source code and
documentation chunks.

```bash
curl -X POST http://localhost:8080/api/v1/ingest \
  -H "Content-Type: application/json" \
  -d '{"source":{"type":"LOCAL_PATH","location":"/absolute/path/to/your/repo"}}'
```

```json
{ "jobId": "ing_9f2a", "status": "RUNNING" }
```

```bash
# Poll status (omit jobId to query the latest job)
curl "http://localhost:8080/api/v1/ingest/status?jobId=ing_9f2a"
```

---

## 2. Repository Q&A (Feature 1)

Ask natural-language questions about the indexed code. Uses RAG with citations.

**Non-streaming:**
```bash
curl -X POST http://localhost:8080/api/v1/chat \
  -H "Content-Type: application/json" \
  -d '{"conversationId":"conv_123","question":"Where is JWT validation handled?"}'
```

```json
{
  "conversationId": "conv_123",
  "answer": "JWT validation happens in JwtAuthFilter ...",
  "sources": [
    { "filePath": "src/main/java/com/example/JwtAuthFilter.java", "startLine": 42, "endLine": 61, "score": 0.91 }
  ],
  "usage": { "promptTokens": 812, "completionTokens": 96 }
}
```

**Streaming (SSE):**
```bash
curl -N -X POST http://localhost:8080/api/v1/chat/stream \
  -H "Content-Type: application/json" \
  -d '{"conversationId":"conv_123","question":"What about its unit tests?"}'
```

Events arrive as `token`, then `sources`, then `done`:

```
event: token
data: {"content":"The filter "}

event: token
data: {"content":"has tests in "}

event: sources
data: {"sources":[{"filePath":"...","startLine":10,"endLine":24}]}

event: done
data: {"conversationId":"conv_123"}
```

> Because a `conversationId` is reused, the second question resolves "its" from conversation memory.

---

## 3. Code Explanation (Feature 2)

Explain a file, class, method, or call flow. `depth` is one of `OVERVIEW`, `DETAILED`, or `TRACE`.

```bash
curl -X POST http://localhost:8080/api/v1/explain \
  -H "Content-Type: application/json" \
  -d '{
        "target": {"type":"METHOD","path":"src/main/java/com/example/OrderService.java","symbol":"checkout"},
        "depth": "DETAILED"
      }'
```

```json
{
  "conversationId": "conv_456",
  "target": { "type": "METHOD", "path": "...", "symbol": "checkout" },
  "depth": "DETAILED",
  "explanation": "The checkout method validates the cart, computes totals, ..."
}
```

Stream with `/api/v1/explain/stream` (emits `token` then `done` events only).

---

## 4. Test Generation (Feature 3)

Draft a test plan (and generated test source) for a class or method. The model inspects existing
tests to match the project's framework, or you can force one with `frameworkOverride`.

```bash
curl -X POST http://localhost:8080/api/v1/tests/generate \
  -H "Content-Type: application/json" \
  -d '{"target":{"type":"METHOD","path":"src/main/java/com/example/PriceCalculator.java","symbol":"applyDiscount"}}'
```

```json
{
  "framework": "JUnit 5 + Mockito",
  "targetClass": "com.example.PriceCalculator",
  "targetMethod": "applyDiscount",
  "cases": [
    {
      "name": "applies percentage discount",
      "scenario": "positive rate on a non-zero price",
      "mocks": [],
      "assertions": ["price equals original * (1 - rate)"]
    }
  ],
  "code": "package com.example;\n\nimport org.junit.jupiter.api.Test; ..."
}
```

---

## 5. Pull Request Summarization (Feature 4)

Summarize a live GitHub PR by reference or URL. `mode` is `summary` (default) or `description`.

**By reference (structured summary):**
```bash
curl -X POST http://localhost:8080/api/v1/pull-requests/summarize \
  -H "Content-Type: application/json" \
  -d '{"owner":"spring-projects","repo":"spring-ai","pullNumber":1234,"mode":"summary"}'
```

**By URL (generated Markdown description):**
```bash
curl -X POST http://localhost:8080/api/v1/pull-requests/summarize \
  -H "Content-Type: application/json" \
  -d '{"url":"https://github.com/spring-projects/spring-ai/pull/1234","mode":"description"}'
```

Both return a `PullRequestBrief` with PR metadata and `changedFiles`; `summary` is populated for
`mode=summary` and `description` for `mode=description`:

```json
{
  "owner": "spring-projects", "repo": "spring-ai", "number": 1234,
  "title": "Add streaming support", "author": "ada", "state": "open",
  "baseRef": "main", "headRef": "feature/streaming",
  "additions": 210, "deletions": 15,
  "changedFiles": [ { "filename": "ChatClient.java", "status": "modified", "additions": 120, "deletions": 0 } ],
  "summary": {
    "summary": "Introduces streaming chat support.",
    "changes": [ { "path": "ChatClient.java", "summary": "Adds stream() returning Flux<ChatResponse>" } ],
    "risks": [ { "area": "core", "description": "Backpressure not handled on large streams", "severity": "medium" } ],
    "testSuggestions": ["Verify cancellation closes resources", "Test error propagation mid-stream"]
  },
  "description": null
}
```

---

## 6. Documentation Search (Feature 5)

Semantic search and grounded Q&A over the project's documentation corpus. Supported `docType`
labels: `README`, `ADR`, `DESIGN`, `RUNBOOK`, `WIKI`, `GUIDE`, `API_DOC`, `CHANGELOG`, `TUTORIAL`,
`REFERENCE`.

**Ranked search (no synthesis):**
```bash
curl -X POST http://localhost:8080/api/v1/docs/search \
  -H "Content-Type: application/json" \
  -d '{"query":"How do we handle database migrations?","filters":{"docTypes":["ADR","RUNBOOK"],"topK":5}}'
```

```json
[
  {
    "filePath": "docs/adr/0012-migrations.md",
    "startLine": 12,
    "endLine": 20,
    "language": "markdown",
    "docType": "ADR",
    "score": 0.93,
    "text": "We use Flyway for versioned migrations ..."
  }
]
```

**Ask (RAG answer with citations, streaming):**
```bash
curl -N -X POST http://localhost:8080/api/v1/docs/ask \
  -H "Content-Type: application/json" \
  -d '{"question":"What is our deployment process?","filters":{"docTypes":["RUNBOOK"]}}'
```

Streams `token`, then `sources`, then `done` events (same protocol as chat streaming).

---

## 7. Conversation Memory

Retrieve or clear a conversation's rolling message history.

```bash
curl http://localhost:8080/api/v1/conversations/conv_123
curl -X DELETE http://localhost:8080/api/v1/conversations/conv_123
```

```json
{
  "conversationId": "conv_123",
  "messages": [
    { "type": "user", "text": "Where is JWT validation handled?" },
    { "type": "assistant", "text": "JWT validation happens in JwtAuthFilter ..." }
  ]
}
```

---

## Error handling

Errors use a consistent envelope. Example:

```bash
curl -X POST http://localhost:8080/api/v1/chat \
  -H "Content-Type: application/json" \
  -d '{"question":""}'
```

```json
{
  "error": { "code": "INVALID_REQUEST", "message": "question must not be blank" },
  "timestamp": "2026-12-05T10:00:00Z"
}
```

See [api-design.md](api-design.md) for the full list of error codes.
