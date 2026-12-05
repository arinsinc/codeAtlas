package com.codeatlas.docs;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.Filter;
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder;
import org.springframework.stereotype.Service;

import reactor.core.publisher.Flux;

import com.codeatlas.assistant.dto.Source;
import com.codeatlas.config.CodeAtlasProperties;
import com.codeatlas.docs.dto.DocChunk;
import com.codeatlas.docs.dto.DocsAskRequest;
import com.codeatlas.docs.dto.DocsRetrievalFilters;
import com.codeatlas.docs.dto.DocsSearchRequest;

/**
 * Semantic search and grounded Q&amp;A over indexed documentation chunks (Phase 7).
 * Retrieval is constrained to {@code docType != CODE} metadata by default.
 */
@Service
public class DocsService {

    private final VectorStore vectorStore;

    private final ChatClient chatClient;

    private final DocsPromptBuilder promptBuilder;

    private final CodeAtlasProperties properties;

    public DocsService(VectorStore vectorStore, ChatClient chatClient,
            DocsPromptBuilder promptBuilder, CodeAtlasProperties properties) {
        this.vectorStore = vectorStore;
        this.chatClient = chatClient;
        this.promptBuilder = promptBuilder;
        this.properties = properties;
    }

    public List<DocChunk> search(DocsSearchRequest request) {
        DocsRetrievalFilters filters = request.filters();
        return search(request.query(), filters.docTypes(), filters.topK(), filters.similarityThreshold());
    }

    public DocsAskStream ask(DocsAskRequest request) {
        String conversationId = resolveConversationId(request.conversationId());
        DocsRetrievalFilters filters = request.filters();
        List<DocChunk> chunks = search(request.question(), filters.docTypes(), filters.topK(),
                filters.similarityThreshold());

        Flux<String> tokens = chatClient.prompt()
                .system(promptBuilder.build(properties.getSystemPrompt(), chunks))
                .user(request.question())
                .advisors(spec -> spec.param(ChatMemory.CONVERSATION_ID, conversationId))
                .stream()
                .content();

        return new DocsAskStream(conversationId, toSources(chunks), tokens);
    }

    private List<DocChunk> search(String query, List<String> docTypes, Integer topK, Double threshold) {
        int resolvedTopK = topK != null ? topK : properties.getDocs().getTopK();
        double resolvedThreshold = threshold != null ? threshold : properties.getDocs().getSimilarityThreshold();

        SearchRequest.Builder request = SearchRequest.builder()
                .query(query)
                .topK(resolvedTopK)
                .similarityThreshold(resolvedThreshold);

        Filter.Expression filter = buildFilter(docTypes);
        if (filter != null) {
            request.filterExpression(filter);
        }

        return vectorStore.similaritySearch(request.build()).stream()
                .map(this::toChunk)
                .toList();
    }

    private Filter.Expression buildFilter(List<String> docTypes) {
        List<String> labels = (docTypes == null || docTypes.isEmpty())
                ? DocType.docLabels()
                : docTypes.stream().map(String::toUpperCase).toList();
        return new FilterExpressionBuilder().in("docType", labels.toArray()).build();
    }

    private DocChunk toChunk(Document document) {
        Map<String, Object> metadata = document.getMetadata();
        double score = document.getScore() != null ? document.getScore() : 0.0;
        return new DocChunk(
                asString(metadata.get("filePath")),
                asInt(metadata.get("startLine")),
                asInt(metadata.get("endLine")),
                asString(metadata.get("language")),
                asString(metadata.get("docType")),
                score,
                document.getText());
    }

    private List<Source> toSources(List<DocChunk> chunks) {
        return chunks.stream()
                .map(chunk -> new Source(chunk.filePath(), chunk.startLine(), chunk.endLine(), chunk.score()))
                .toList();
    }

    private String resolveConversationId(String requested) {
        if (requested != null && !requested.isBlank()) {
            return requested;
        }
        return "conv_" + UUID.randomUUID().toString().replace("-", "").substring(0, 8);
    }

    private String asString(Object value) {
        return value != null ? value.toString() : "";
    }

    private int asInt(Object value) {
        if (value instanceof Number number) {
            return number.intValue();
        }
        if (value instanceof String text) {
            try {
                return Integer.parseInt(text);
            }
            catch (NumberFormatException ignored) {
                return 0;
            }
        }
        return 0;
    }

    /**
     * Result of a streaming documentation Q&amp;A request, ready to be rendered as SSE events.
     */
    public record DocsAskStream(String conversationId, List<Source> sources, Flux<String> tokens) {
    }
}
