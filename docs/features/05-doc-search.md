# Feature 5 — Documentation Search

## Summary

Semantic search over the project's documentation corpus — READMEs, ADRs (architecture decision records),
design docs, runbooks, and wiki pages — with natural-language queries and grounded answers.

## User Stories

- As a developer, I want to ask "what's our deployment process?" and get an answer drawn from the runbooks.
- As an architect, I want to find ADRs related to "database choice" without knowing their exact titles.
- As a maintainer, I want a search endpoint that returns relevant doc sections, not just keyword hits.

## Functional Requirements

1. Ingest documentation files separately from source code, tagged with `docType` metadata.
   Supported labels: `README`, `ADR`, `DESIGN`, `RUNBOOK`, `WIKI`, `GUIDE`, `API_DOC`,
   `CHANGELOG`, `TUTORIAL`, and `REFERENCE` (detected heuristically from file path/name).
2. Support two modes:
   - **Search** → return ranked matching sections (no synthesis).
   - **Ask** → RAG answer synthesized from retrieved sections with citations.
3. Filter by doc type, directory, or tags.
4. Stream answers via SSE for the `ask` mode.
5. Keep docs refreshed via re-ingestion (full or incremental by changed paths).

## Inputs / Outputs

**Search request:**
```json
{
  "query": "How do we handle database migrations?",
  "filters": { "docTypes": ["adr", "runbook"], "topK": 5 }
}
```

**Search response** (an array of `DocChunk` objects):
```json
[
  {
    "filePath": "docs/adr/0012-migrations.md",
    "startLine": 12,
    "endLine": 20,
    "language": "markdown",
    "docType": "adr",
    "score": 0.93,
    "text": "We use Flyway for versioned migrations ..."
  }
]
```

## Spring AI Building Blocks

Embeddings, vector store (with `docType` metadata filters), RAG, chat model, prompt templates, streaming.

## Edge Cases

- **No docs indexed** → return guidance to run ingestion; do not return empty/synthetic results silently.
- **Overlapping/duplicate content** → deduplicate by content hash at ingestion.
- **Stale docs** → expose an `indexedAt` timestamp and an incremental refresh endpoint.

## Acceptance Criteria

- [ ] Search returns semantically relevant sections even when keywords differ from the query.
- [ ] `docType` filters are respected.
- [ ] `ask` mode returns answers with doc citations.
- [ ] Incremental re-ingestion updates only changed docs.
