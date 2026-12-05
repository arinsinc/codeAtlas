# Project Overview & Goals

## 1. Vision

codeAtlas is a developer workspace that turns a code repository into something you can *talk to*. Instead of
manually grepping through files, tracing call stacks, and piecing together scattered documentation, a developer
asks questions in natural language and gets grounded, accurate answers backed by the actual code.

## 2. Problem Statement

Developers spend a large fraction of their time understanding code they did not write: onboarding into a new
codebase, debugging unfamiliar modules, reviewing teammates' changes, and locating relevant documentation.
Existing tools require either manual navigation or return generic LLM answers that are not grounded in the
specific repository.

codeAtlas solves this by:

- **Indexing** repository code and documentation into a vector store for semantic retrieval.
- **Grounding** every answer in retrieved source, so responses cite real files and lines.
- **Executing actions** through tool calling (e.g., reading a file, fetching a PR) rather than guessing.
- **Maintaining context** across a conversation via conversation memory.

## 3. Goals

1. Answer repository-specific questions with cited, verifiable evidence.
2. Explain code at multiple levels (file, class, method, end-to-end flow).
3. Draft test cases (unit + integration) consistent with the project's existing test style.
4. Summarize pull requests and surface potential risks.
5. Provide semantic search across project documentation.
6. Demonstrate the complete Spring AI capability surface in a single, cohesive application.

## 4. Non-Goals (Out of Scope for v1)

- Hosting a general-purpose chatbot unrelated to the indexed repository.
- Editing or writing production code autonomously (assistant is read/explain/draft only).
- A full IDE plugin or VS Code extension (v1 exposes a REST/SSE API; a thin web UI is optional).
- Multi-tenant SaaS; v1 is single-project/single-workspace.
- Fine-tuning models; v1 relies on prompting, RAG, and tool use.

## 5. Tech Stack

| Layer | Choice | Notes |
|-------|--------|-------|
| Language | Java 25 | Matches the configured project SDK (Corretto 25) |
| Framework | Spring Boot 4.2.0 | Auto-configuration, actuators, web |
| AI | Spring AI | Unified `ChatModel`, `EmbeddingModel`, `VectorStore`, advisors, tools |
| Vector Store | Pluggable | Default dev profile: `SimpleVectorStore` (in-memory/file); production: PGVector / Redis / Qdrant |
| LLM | Pluggable | OpenAI, Azure OpenAI, Anthropic, Ollama, Mistral via Spring AI starters |
| Build | Maven | `spring-boot-starter-parent` + Spring AI BOM |
| API | Spring Web (REST + SSE) | JSON endpoints + streaming via `Server-Sent Events` |
| External | GitHub API | PR data, diffs, file contents, repository metadata |

## 6. Terminology

- **Document**: A unit of indexed content (a code chunk, a README section, an ADR) with metadata.
- **Chunk**: A smaller split of a larger file, sized for effective embedding and retrieval.
- **Embedding**: A dense vector representing the meaning of a chunk.
- **Vector Store**: Storage that supports similarity search over embeddings.
- **RAG (Retrieval-Augmented Generation)**: Query → retrieve relevant chunks → augment prompt → generate answer.
- **Tool**: A function the model can call to perform a side effect or fetch live data.
- **Advisor**: A Spring AI pipeline component (e.g., retrieval, memory) that intercepts/transforms chat requests.
- **Structured Output**: Forcing the model to emit data that maps to a known Java type (e.g., a `TestPlan` record).
