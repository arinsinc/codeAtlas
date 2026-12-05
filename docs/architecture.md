# Architecture

## 1. System Context

codeAtlas is a Spring Boot service that sits between the user and two external systems: the LLM provider
and the source-of-truth for code/docs (Git repository, GitHub API).

```mermaid
flowchart LR
    U[Developer / Client] -->|REST + SSE| CA[codeAtlas Service]
    CA -->|Chat + Embeddings| LLM[LLM Provider\nOpenAI / Azure / Anthropic / Ollama]
    CA -->|File contents, PRs, diffs| GH[GitHub API]
    CA -->|Similarity search| VS[(Vector Store)]
    CA -->|Session + memory state| DB[(Metadata Store)]
```

## 2. Container / Component View

```mermaid
flowchart TB
    subgraph API["API Layer (Spring Web)"]
        ChatCtrl[ChatController]
        IngestCtrl[IngestionController]
        PRCtrl[PullRequestController]
        SearchCtrl[SearchController]
    end

    subgraph Services["Service Layer"]
        IngestionSvc[IngestionService]
        RetrievalSvc[RetrievalService]
        AssistantSvc[AssistantService]
        PRSvc[PullRequestService]
        MemorySvc[ConversationMemoryService]
    end

    subgraph AI["Spring AI Abstraction"]
        ChatClient[ChatClient]
        EmbedModel[EmbeddingModel]
        VectorStore[VectorStore]
        Advisors[Advisors\nRAG + Memory + Logging]
        Tools[Tool Registry]
    end

    subgraph Infra["Infrastructure"]
        Chunker[Document Reader / Splitter]
        GitRepo[Git / GitHub Connector]
        VectorDB[(Vector Store\nPGVector / Redis / Qdrant)]
        MemStore[(ChatMemory Store)]
    end

    ChatCtrl --> AssistantSvc
    IngestCtrl --> IngestionSvc
    PRCtrl --> PRSvc
    SearchCtrl --> RetrievalSvc

    AssistantSvc --> ChatClient
    AssistantSvc --> MemorySvc
    RetrievalSvc --> VectorStore
    IngestionSvc --> Chunker --> EmbedModel --> VectorStore
    IngestionSvc --> GitRepo
    PRSvc --> GitRepo
    ChatClient --> Advisors
    ChatClient --> Tools
    MemorySvc --> MemStore
```

## 3. Core Components

| Component | Responsibility |
|-----------|----------------|
| **IngestionService** | Crawl the repository, read source/docs, split into chunks, embed, and upsert into the vector store. |
| **RetrievalService** | Embed a user query and run similarity search against the vector store; apply filters (file, language, path). |
| **AssistantService** | Orchestrate the chat pipeline: build system prompt, attach retrieval advisor + memory advisor, invoke `ChatClient`. |
| **PullRequestService** | Fetch PR metadata, diff, and changed files from GitHub; prepare a summarization prompt. |
| **ConversationMemoryService** | Create/load a per-conversation `ChatMemory` so multi-turn context is preserved. |
| **Tool Registry** | Expose callable functions (`readFile`, `listFiles`, `searchCode`, `getPullRequest`) to the model. |

## 4. Ingestion Flow

```mermaid
sequenceDiagram
    participant C as Client
    participant I as IngestionService
    participant R as DocumentReader/Splitter
    participant E as EmbeddingModel
    participant V as VectorStore

    C->>I: POST /ingest (repo path/URL)
    I->>R: enumerate + read files
    R->>R: split into chunks (token-aware)
    R->>E: embed each chunk
    E->>V: upsert(id, vector, text, metadata)
    V-->>I: count indexed
    I-->>C: ingestion summary (files, chunks, duration)
```

## 5. Query / RAG Flow

```mermaid
sequenceDiagram
    participant C as Client
    participant A as AssistantService
    participant M as MemoryAdvisor
    participant Q as RetrievalAdvisor
    participant V as VectorStore
    participant L as LLM

    C->>A: POST /chat (question + conversationId)
    A->>M: load conversation history
    A->>Q: augment with context
    Q->>V: embed(question) + similarity search (top-k)
    V-->>Q: relevant chunks (+citations)
    Q->>L: prompt = system + context + history + question
    L-->>C: answer (streamed via SSE) with source references
```

## 6. Streaming Flow

For `/chat/stream`, the `ChatClient` returns a reactive `Flux<ChatResponse>`. The controller maps each token
to an `application/x-ndjson` / SSE event so the client renders the answer progressively while sources arrive
in a final metadata event.

## 7. Key Design Decisions

1. **Pluggable providers** — everything goes through Spring AI interfaces (`ChatModel`, `EmbeddingModel`,
   `VectorStore`), so switching OpenAI ↔ Ollama ↔ Azure is a config change, not a code change.
2. **Advisors, not hand-rolled RAG** — use Spring AI's `QuestionAnswerAdvisor` / `RetrievalAugmentationAdvisor`
   and `MessageChatMemoryAdvisor` to keep concerns modular and testable.
3. **Chunk metadata carries citations** — every chunk stores `filePath`, `startLine`, `endLine`, `language`
   so answers can cite precise locations.
4. **Tools for live/authoritative data** — file contents and PR data are fetched via tools so the model is
   grounded in current state rather than a possibly-stale index.
5. **Session-scoped memory** — memory is keyed by `conversationId` and stored in a `ChatMemory` implementation
   (in-memory for dev, Redis/JDBC for production).

## 8. Deployment Topology (target)

- **Dev / local:** single process, `SimpleVectorStore` persisted to disk, Ollama or OpenAI.
- **Production:** containerized service; `VectorStore` backed by PGVector/Redis/Qdrant; `ChatMemory` in Redis;
  GitHub App credentials for higher API rate limits.
