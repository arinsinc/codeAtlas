# Spring AI Concepts — Mapped to codeAtlas

This document maps each core Spring AI capability to how codeAtlas uses it, so the workspace doubles as a
working reference implementation of the Spring AI feature surface.

## 1. Chat Models

- **Spring AI building block:** `ChatModel` / `ChatClient` (unified API over OpenAI, Azure, Anthropic, Ollama, …).
- **codeAtlas usage:** Every feature that generates text (Q&A, explanation, test drafting, PR summary) goes
  through a single configured `ChatClient` bean. System prompts are feature-specific; temperature is tuned
  per feature (low for code facts and structured output, slightly higher for explanations).
- **Why:** One abstraction means the provider is swappable by configuration, and all features share consistent
  logging, retry, and observability.

## 2. Streaming

- **Spring AI building block:** `ChatClient.stream()` returning `Flux<ChatResponse>`; exposed over
  `text/event-stream` (SSE).
- **codeAtlas usage:** The chat and explanation endpoints offer a `/stream` variant so answers render
  token-by-token. A final SSE event carries metadata: retrieved sources, token usage, and latency.
- **Why:** Perceived latency for long code explanations drops dramatically; users see progress immediately.

## 3. Embeddings

- **Spring AI building block:** `EmbeddingModel` and the `Document` abstraction.
- **codeAtlas usage:** Ingestion embeds every code/document chunk; query-time embeds the user question using
  the *same* model for consistent vector space.
- **Why:** Embeddings are the foundation of semantic search — matching intent even when wording differs
  ("how do we log in" ↔ `AuthService.login`).

## 4. Vector Stores

- **Spring AI building block:** `VectorStore` interface with `add(List<Document>)` and `similaritySearch(...)`
  with implementations for PGVector, Redis, Chroma, Qdrant, Milvus, and in-memory `SimpleVectorStore`.
- **codeAtlas usage:** Stores code + doc embeddings with rich metadata; supports filtered search
  (`FilterExpressionBuilder`) to constrain by file path, language, or doc type.
- **Why:** A pluggable `VectorStore` keeps dev simple (in-memory/file) while production can scale to a real
  vector database.

## 5. RAG (Retrieval-Augmented Generation)

- **Spring AI building block:** `QuestionAnswerAdvisor` (or the newer `RetrievalAugmentationAdvisor`) wired
  into the `ChatClient` pipeline.
- **codeAtlas usage:** The Q&A and doc-search features retrieve top-k chunks for the query, inject them into
  the prompt with "answer only from the provided context", and attach citations.
- **Why:** Grounding answers in the actual repository prevents hallucination and makes responses verifiable.

## 6. Tool Calling

- **Spring AI building block:** `@Tool`-annotated methods registered on the `ChatClient`.
- **codeAtlas usage:** Tools give the model read-only, authoritative access to the workspace:
  `readFile(path, range)`, `listDirectory(path)`, `searchCode(query)`, `getFileHistory(path)`,
  `getPullRequest(owner, repo, number)`, `getChangedFiles(owner, repo, number)`, and
  `getDiff(owner, repo, number)`. The model decides when to call them mid-conversation.
- **Why:** Some answers need exact current file contents or PR data that RAG may miss or that live outside
  the index; tools fill that gap deterministically.

## 7. Prompt Templates

- **Spring AI building block:** `PromptTemplate`, `SystemPromptTemplate`, and resource-backed templates.
- **codeAtlas usage:** Each feature has a dedicated system prompt (e.g., "explain this code", "draft tests",
  "summarize this diff", "generate a PR description"). Placeholders are populated with retrieved context,
  tool results, and user input. Prompts are defined inline in the Java service classes (for example,
  `PrSummarizationService` and `DocsPromptBuilder`) rather than in external resource files.
- **Why:** Separating prompt text from Java logic makes prompts editable, testable, and reviewable without
  code changes.

## 8. Structured Output

- **Spring AI building block:** `BeanOutputConverter` (or `StructOutputConverter`) binding model output to a
  Java record; also `OutputParser` for JSON.
- **codeAtlas usage:** Test generation returns a typed `TestPlan` (framework, target class/method, cases,
  code). PR summarization returns a typed `PullRequestSummary` (`summary`, `changes`, `risks`,
  `testSuggestions`) for `mode=summary`, or plain Markdown for `mode=description`. Parsing failures fall
  back to a retry with a corrective prompt.
- **Why:** Typed results are reliable inputs to downstream logic (e.g., rendering, persisting, diffing) and
  avoid brittle string parsing.

## 9. Conversation Memory

- **Spring AI building block:** `ChatMemory` + `MessageChatMemoryAdvisor`.
- **codeAtlas usage:** Each conversation (identified by `conversationId`) maintains a rolling window of prior
  messages via a `ChatMemory` store (in-memory for dev; Redis/JDBC for production). Memory is injected by the
  advisor so follow-up questions ("what about its tests?") resolve context automatically.
- **Why:** Real assistant workflows are multi-turn; memory makes the assistant feel coherent without bloating
  the prompt with the entire history.

## Capability → Feature Matrix

| Capability | Repo Q&A | Code Explain | Test Gen | PR Summary | Doc Search |
|-----------|:--------:|:------------:|:--------:|:----------:|:----------:|
| Chat Models | ✅ | ✅ | ✅ | ✅ | ✅ |
| Streaming   | ✅ | ✅ | ⬜ | ⬜ | ✅ |
| Embeddings  | ✅ | ⬜ | ⬜ | ⬜ | ✅ |
| Vector Store| ✅ | ⬜ | ⬜ | ⬜ | ✅ |
| RAG         | ✅ | ⬜ | ⬜ | ⬜ | ✅ |
| Tool Calling| ✅ | ✅ | ✅ | ✅ | ⬜ |
| Prompt Templates | ✅ | ✅ | ✅ | ✅ | ✅ |
| Structured Output | ⬜ | ⬜ | ✅ | ✅ | ⬜ |
| Conversation Memory | ✅ | ✅ | ⬜ | ⬜ | ⬜ |
