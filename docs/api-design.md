# REST API Design

All endpoints are under `/api/v1`. JSON by default; streaming endpoints use `text/event-stream` (SSE).

## Conventions

- Request/response bodies are `application/json` (unless SSE).
- Errors use a consistent envelope: `{ "error": { "code": "...", "message": "..." }, "timestamp": "..." }`.
- Conversation endpoints accept an optional `conversationId`; omitting it creates a new conversation.

## Endpoint Summary

| Method | Path | Feature | Streaming |
|--------|------|---------|-----------|
| POST | `/api/v1/ingest` | Trigger repository ingestion | No |
| GET  | `/api/v1/ingest/status` | Ingestion job status | No |
| POST | `/api/v1/chat` | Repository Q&A | No |
| POST | `/api/v1/chat/stream` | Repository Q&A | ✅ SSE |
| POST | `/api/v1/explain` | Code explanation | No |
| POST | `/api/v1/explain/stream` | Code explanation | ✅ SSE |
| POST | `/api/v1/tests/generate` | Test generation | No |
| POST | `/api/v1/pull-requests/summarize` | PR summarization | No |
| POST | `/api/v1/docs/search` | Doc search (ranked) | No |
| POST | `/api/v1/docs/ask` | Doc ask (RAG) | ✅ SSE |
| GET  | `/api/v1/conversations/{id}` | Retrieve conversation history | No |
| DELETE | `/api/v1/conversations/{id}` | Clear conversation memory | No |
| GET  | `/api/v1/meta/models` | List configured models/providers | No |

## Key Payloads

### Ingest
```json
POST /api/v1/ingest
{
  "source": { "type": "LOCAL_PATH", "location": "/path/to/repo" },
  "includeDocs": true,
  "options": { "chunkSize": 800, "chunkOverlap": 100 }
}
```
```json
{ "jobId": "ing_9f2a", "status": "RUNNING" }
```

### Chat (non-streaming)
```json
POST /api/v1/chat
{
  "conversationId": "conv_123",
  "question": "Where is JWT validated?",
  "filters": { "paths": ["src/main"], "languages": ["java"], "topK": 5 }
}
```

### Explain
```json
POST /api/v1/explain
{
  "conversationId": "conv_456",
  "target": { "type": "METHOD", "path": "src/main/java/.../OrderService.java", "symbol": "checkout" },
  "depth": "DETAILED",
  "stream": false
}
```

### Test generation
```json
POST /api/v1/tests/generate
{
  "target": { "type": "METHOD", "path": ".../PriceCalculator.java", "symbol": "applyDiscount" },
  "frameworkOverride": null
}
```

### PR summarization
```json
POST /api/v1/pull-requests/summarize
{ "owner": "acme", "repo": "shop", "pullNumber": 142, "mode": "summary" }
```
```json
POST /api/v1/pull-requests/summarize
{ "url": "https://github.com/acme/shop/pull/142", "mode": "description" }
```

### Doc search
```json
POST /api/v1/docs/search
{
  "query": "How do we handle migrations?",
  "filters": { "docTypes": ["ADR"], "topK": 5 }
}
```

## Streaming Event Protocol (SSE)

```
event: token
data: {"content":"JWT validation "}

event: token
data: {"content":"happens in JwtAuthFilter"}

event: sources
data: {"sources":[{"filePath":"...","startLine":42,"endLine":61}]}

event: done
data: {"conversationId":"conv_123","usage":{"completionTokens":180}}
```

## Error Codes

| Code | Meaning |
|------|---------|
| `INVALID_REQUEST` | Malformed, missing, or out-of-range input |
| `REPO_NOT_INDEXED` | No ingestion has run yet (or job id not found) |
| `STRUCTURED_OUTPUT_PARSE_FAILED` | Model output did not map to the expected type |
| `GITHUB_API_ERROR` | GitHub API returned an error or the PR/repo was not found/authorized |
| `UPSTREAM_UNAVAILABLE` | AI provider or external service is unreachable |
| `INTERNAL_ERROR` | Unexpected server-side failure |
