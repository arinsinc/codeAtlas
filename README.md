# codeAtlas — AI-Powered Developer Workspace

**codeAtlas** is an AI-powered coding assistant that understands your repositories. It answers questions
about your code, explains how things work, drafts tests, summarizes pull requests, and searches your
project documentation — all through a natural-language interface.

Built on **Spring Boot** and **Spring AI**, codeAtlas demonstrates the full range of modern LLM
application capabilities: chat models, streaming responses, embeddings, vector stores, retrieval-augmented
generation (RAG), tool calling, prompt templates, structured output, and conversation memory.

> **Status:** Phase 0 (scaffolding + provider wiring + streaming chat), Phase 1
> (repository ingestion pipeline), Phase 4 (tool calling & code explanation), and
> Phase 5 (structured output & test generation) are implemented. See
> [`docs/implementation-plan.md`](docs/implementation-plan.md) for the full roadmap.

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

## Tech Stack

- **Language / Runtime:** Java 25 (Corretto)
- **Framework:** Spring Boot 4.2.0
- **AI Layer:** Spring AI (chat, embeddings, vector stores, RAG, tool calling, memory)
- **Build:** Maven
- **Vector Store (pluggable):** PGVector, Redis, Chroma, Qdrant, or in-memory (SimpleVectorStore)
- **LLM Provider (pluggable):** OpenAI, Azure OpenAI, Anthropic, Ollama (local), and others via Spring AI starters
- **External Integration:** GitHub REST API / GraphQL for PRs and repository metadata

## Quick Start

Requires JDK 25 and Maven. The `dev` profile (active by default) uses a local Ollama instance.
Ollama is only needed for AI endpoints: the application starts even when it is not running.

```bash
# 1. (Optional, for AI features) Start Ollama and pull the default models
ollama pull qwen2.5-coder:7b
ollama pull nomic-embed-text

# 2. Build & run (Ollama on http://localhost:11434 by default)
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
  -d '{"prompt":"Explain the project structure."}'
```

For OpenAI (production), run with the `prod` profile and an API key:

```bash
OPENAI_API_KEY=sk-... mvn spring-boot:run -Dspring-boot.run.profiles=prod
```

See [docs/implementation-plan.md](docs/implementation-plan.md) for the roadmap.
