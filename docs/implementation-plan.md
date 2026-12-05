# Implementation Plan

A phased roadmap to build codeAtlas. Each phase is independently shippable and de-risks the next.
Phases 0–2 establish the foundation; phases 3–7 layer features on top.

## Phase 0 — Project Scaffolding & Provider Wiring

**Goal:** A running Spring Boot app that can call a chat model and stream a response.

- [x] Generate Spring Boot 4.2.0 project (Maven, Java 25) with Spring Web + Actuator.
- [x] Add Spring AI BOM + a chat starter (OpenAI and/or Ollama for local dev).
- [x] Configure a `ChatClient` bean with a default system prompt.
- [x] Add `GET /api/v1/meta/models` health/version endpoint.
- [x] Establish config-driven provider selection (default local Ollama; cloud OpenAI via env vars, no profile needed).

**Deliverable:** `curl` a prompt and receive a streamed answer.
**Exit criteria:** streaming chat works end-to-end against a live model.

## Phase 1 — Ingestion Pipeline

**Goal:** Index a repository into a vector store.

- [x] Implement file crawling + filtering (ignore `.git`, build output, binary files).
- [x] Implement token-aware chunking (`TokenTextSplitter`) with overlap.
- [x] Implement `EmbeddingModel` integration and `VectorStore` upsert with metadata
      (`filePath`, `startLine`, `endLine`, `language`).
- [x] Add `POST /api/v1/ingest` + `GET /api/v1/ingest/status` (async job).
- [x] Persist ingestion state so re-ingestion is possible.

**Deliverable:** a repository is indexed and searchable via a low-level similarity probe.
**Exit criteria:** similarity search returns relevant chunks for sample queries.

## Phase 2 — RAG Question Answering (Feature 1)

**Goal:** The flagship Q&A feature.

- [x] Implement `RetrievalService` (query embedding + filtered similarity search).
- [x] Wire `QuestionAnswerAdvisor` into the chat pipeline with citation metadata.
- [x] Add `POST /api/v1/chat` and `POST /api/v1/chat/stream`.
- [x] Add "answer only from context / admit when unknown" prompt behavior.

**Deliverable:** grounded, citable Q&A.
**Exit criteria:** answers cite correct files for known questions; unknown questions are handled honestly.

## Phase 3 — Conversation Memory

**Goal:** Multi-turn coherence.

- [x] Implement `ChatMemory` bean (in-memory for dev; Redis/JDBC for prod).
- [x] Add `MessageChatMemoryAdvisor` with a rolling window.
- [x] Add conversation endpoints (`GET`/`DELETE /api/v1/conversations/{id}`).

**Deliverable:** follow-up questions resolve context.
**Exit criteria:** "what about its tests?" after explaining a class works correctly.

## Phase 4 — Tool Calling & Code Explanation (Feature 2)

**Goal:** Authoritative file access + targeted explanation.

- [x] Implement `@Tool` methods: `readFile`, `listDirectory`, `searchCode`, `getFileHistory`.
- [x] Register tools on the chat client.
- [x] Add `POST /api/v1/explain` (+ `/stream`) with `overview`/`detailed`/`trace` depths.

**Deliverable:** model can read exact code and explain targeted symbols/flows.
**Exit criteria:** explanation of a multi-file flow is correct and trace follows the call graph.

## Phase 5 — Structured Output & Test Generation (Feature 3)

**Goal:** Typed results + test drafting.

- [x] Define `TestPlan` record and a `BeanOutputConverter`.
- [x] Implement style detection from existing tests via tools.
- [x] Add `POST /api/v1/tests/generate` with retry-on-parse-failure.

**Deliverable:** runnable-looking test drafts as typed output.
**Exit criteria:** `TestPlan` deserializes reliably and code reflects project test style.

## Phase 6 — GitHub Integration & PR Summarization (Feature 4)

**Goal:** Summarize PRs from live GitHub data.

- [x] Add GitHub client + tool methods (`getPullRequest`, `getChangedFiles`, `getDiff`).
- [x] Implement diff chunking + map-reduce summarization for large PRs.
- [x] Define `PullRequestSummary` structured output.
- [x] Add `POST /api/v1/pull-requests/summarize` with `summary` and `description` modes and URL support.

**Deliverable:** reviewer-ready PR briefs.
**Exit criteria:** summary covers all changed files and surfaces real risks; large PRs don't overflow context.

## Phase 7 — Documentation Search (Feature 5)

**Goal:** Semantic doc search + doc-specific ask.

- [x] Extend ingestion to tag docs with `docType`.
- [x] Add `POST /api/v1/docs/search` and `POST /api/v1/docs/ask` (streaming).
- [x] Add incremental re-ingestion by changed paths.

**Deliverable:** complete feature set.
**Exit criteria:** all five features work end-to-end.

## Cross-Cutting Work (any phase)

- **Testing:** unit tests for chunker/retrieval/converters; integration tests with a mock `ChatModel` and
  in-memory `VectorStore`; `@SpringBootTest` with a stub provider.
- **Observability:** log token usage, latency, and sources per request; expose via Actuator metrics.
- **Security:** never expose provider API keys; sandbox tool calls to read-only operations; validate inputs.
- **Documentation:** keep feature specs and API docs in sync as phases land.

## Milestones

| Milestone | After Phase | Capability |
|-----------|-------------|------------|
| M1 — Foundation | 1 | Index + streaming chat |
| M2 — Q&A MVP | 2–3 | Grounded Q&A with memory |
| M3 — Code Understanding | 4–5 | Explanation + test drafting |
| M4 — GitHub + Docs | 6–7 | PR summaries + doc search |
| M5 — Production hardening | cross-cutting | Observability, security, containerization |

## Risks & Mitigations

| Risk | Mitigation |
|------|-----------|
| Chunking loses cross-file context | Use overlap + hierarchical summaries; rely on tools for exact reads |
| LLM hallucination | RAG grounding + explicit "answer only from context" + citations |
| Provider cost/latency | Streaming + caching embeddings + tunable top-k + local Ollama in dev |
| Structured output parse failures | Retry with corrective prompt + graceful fallback |
| GitHub rate limits | GitHub App auth + caching + on-demand fetching |
| Index staleness | Incremental re-ingestion + `indexedAt` timestamps |
