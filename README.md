# codeAtlas — AI-Powered Developer Workspace

**codeAtlas** is an AI-powered coding assistant that understands your repositories. It answers questions
about your code, explains how things work, drafts tests, summarizes pull requests, and searches your
project documentation — all through a natural-language interface.

Built on **Spring Boot** and **Spring AI**, codeAtlas demonstrates the full range of modern LLM
application capabilities: chat models, streaming responses, embeddings, vector stores, retrieval-augmented
generation (RAG), tool calling, prompt templates, structured output, and conversation memory.

---

## Feature Overview

| # | Feature | What it does | Spring AI building blocks |
|---|---------|--------------|---------------------------|
| 1 | [Repository Q&A](docs/features/01-repository-qa.md) | Answer natural-language questions about a codebase | RAG, embeddings, vector store, chat model, conversation memory |
| 2 | [Code Explanation](docs/features/02-code-explanation.md) | Explain files, classes, methods, and call flows in plain language | Chat model, prompt templates, streaming, tool calling |
| 3 | [Test Generation](docs/features/03-test-generation.md) | Draft unit/integration tests for existing code | Chat model, structured output, prompt templates, tool calling |
| 4 | [Pull Request Summarization](docs/features/04-pr-summarization.md) | Summarize PRs, review diffs, highlight risks | Tool calling (GitHub), chat model, prompt templates, structured output |
| 5 | [Documentation Search](docs/features/05-doc-search.md) | Semantic search over project docs (READMEs, ADRs, wiki) | Embeddings, vector store, RAG, streaming |

## Documentation Index

- [Project Overview & Goals](docs/overview.md)
- [Architecture](docs/architecture.md)
- [Spring AI Concepts (mapped to codeAtlas)](docs/spring-ai-concepts.md)
- Feature specifications (in [`docs/features/`](docs/features/))
- [REST API Design](docs/api-design.md)
- [Implementation Plan](docs/implementation-plan.md)
- [Feature Tutorial (end-to-end usage)](docs/tutorial.md)

## Tech Stack

- **Language / Runtime:** Java 25 (Corretto)
- **Framework:** Spring Boot 4.2.0
- **AI Layer:** Spring AI (chat, embeddings, vector stores, RAG, tool calling, memory)
- **Build:** Maven
- **Vector Store (pluggable):** PGVector, Redis, Chroma, Qdrant, or in-memory (SimpleVectorStore)
- **LLM Provider (pluggable):** OpenAI, Azure OpenAI, Anthropic, Ollama (local), and others via Spring AI starters
- **External Integration:** GitHub REST API / GraphQL for PRs and repository metadata

## Quick Start

Requires JDK 25 and Maven. The AI provider and models are fully configurable via environment
variables — no code or profile changes required. Defaults target a local Ollama instance, and
you can switch to a cloud API (OpenAI) with a single variable. The model server is only needed
for AI endpoints: the application starts even when it is not running.

| Variable | Default | Purpose |
|----------|---------|---------|
| `CODEATLAS_AI_PROVIDER` | `ollama` | Sets both the chat and embedding provider (`ollama` \| `openai`) |
| `CODEATLAS_CHAT_PROVIDER` | (from `CODEATLAS_AI_PROVIDER`) | Overrides just the chat provider |
| `CODEATLAS_EMBEDDING_PROVIDER` | (from `CODEATLAS_AI_PROVIDER`) | Overrides just the embedding provider |
| `OLLAMA_BASE_URL` | `http://localhost:11434` | Ollama server URL |
| `OLLAMA_CHAT_MODEL` | `qwen2.5-coder:7b` | Ollama chat model |
| `OLLAMA_EMBEDDING_MODEL` | `nomic-embed-text` | Ollama embedding model |
| `OPENAI_API_KEY` | *(empty)* | OpenAI API key (required for the `openai` provider) |
| `OPENAI_CHAT_MODEL` | `gpt-4o-mini` | OpenAI chat model |
| `OPENAI_EMBEDDING_MODEL` | `text-embedding-3-small` | OpenAI embedding model |

```bash
# 1. (Optional, for AI features) Start Ollama and pull the default models
ollama pull qwen2.5-coder:7b
ollama pull nomic-embed-text

# 2. Build & run (local Ollama on http://localhost:11434 by default)
mvn spring-boot:run

# 3. Health / configured models
curl http://localhost:8080/api/v1/meta/models

# 4. Index a repository
curl -X POST http://localhost:8080/api/v1/ingest \
  -H "Content-Type: application/json" \
  -d '{"source":{"type":"LOCAL_PATH","location":"/absolute/path/to/repo"}}'

curl "http://localhost:8080/api/v1/ingest/status"

# 5. Stream a chat answer
curl -N -X POST http://localhost:8080/api/v1/chat/stream \
  -H "Content-Type: application/json" \
  -d '{"question":"Explain the project structure."}'
```

To use a cloud API (OpenAI), just point the provider at it and supply a key:

```bash
CODEATLAS_AI_PROVIDER=openai OPENAI_API_KEY=sk-... mvn spring-boot:run
```

See [docs/implementation-plan.md](docs/implementation-plan.md) for the roadmap.
