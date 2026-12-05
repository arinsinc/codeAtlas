package com.codeatlas.rag;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;

import com.codeatlas.config.CodeAtlasProperties;
import com.codeatlas.rag.dto.RetrievalFilters;
import com.codeatlas.rag.dto.RetrievedChunk;

class RetrievalServiceTest {

    private VectorStore vectorStore;

    private RetrievalService service;

    @BeforeEach
    void setUp() {
        vectorStore = mock(VectorStore.class);
        service = new RetrievalService(vectorStore, new CodeAtlasProperties());
    }

    @Test
    void usesDefaultsWhenNoFiltersProvided() {
        when(vectorStore.similaritySearch(any(SearchRequest.class)))
                .thenReturn(List.of(document("A.java", 1, 2, "java", 0.8, "text")));

        List<RetrievedChunk> result = service.search("query", null);

        SearchRequest request = captureRequest();
        assertThat(request.getTopK()).isEqualTo(5);
        assertThat(request.getSimilarityThreshold()).isEqualTo(0.0);
        assertThat(request.getFilterExpression()).isNull();
        assertThat(result).hasSize(1);
        assertThat(result.get(0).filePath()).isEqualTo("A.java");
        assertThat(result.get(0).startLine()).isEqualTo(1);
        assertThat(result.get(0).endLine()).isEqualTo(2);
        assertThat(result.get(0).score()).isEqualTo(0.8);
    }

    @Test
    void overFetchesAndPostFiltersByPathPrefix() {
        when(vectorStore.similaritySearch(any(SearchRequest.class))).thenReturn(List.of(
                document("src/main/java/A.java", 1, 2, "java", 0.9, "in path"),
                document("src/test/java/B.java", 3, 4, "java", 0.8, "not in path"),
                document("README.md", 5, 6, "markdown", 0.7, "also not")));

        List<RetrievedChunk> result = service.search("query",
                new RetrievalFilters(List.of("src/main/java"), null, null, null));

        SearchRequest request = captureRequest();
        assertThat(request.getTopK()).isEqualTo(15); // 5 * PATH_FILTER_FETCH_FACTOR
        assertThat(result).hasSize(1);
        assertThat(result.get(0).filePath()).isEqualTo("src/main/java/A.java");
    }

    @Test
    void capsResultsAtRequestedTopK() {
        when(vectorStore.similaritySearch(any(SearchRequest.class))).thenReturn(List.of(
                document("A.java", 1, 2, "java", 0.9, "a"),
                document("B.java", 3, 4, "java", 0.8, "b"),
                document("C.java", 5, 6, "java", 0.7, "c")));

        List<RetrievedChunk> result = service.search("query",
                new RetrievalFilters(null, null, 2, null));

        assertThat(result).hasSize(2);
    }

    @Test
    void rejectsBlankQuery() {
        assertThatThrownBy(() -> service.search("   ", null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    private SearchRequest captureRequest() {
        ArgumentCaptor<SearchRequest> captor = ArgumentCaptor.forClass(SearchRequest.class);
        verify(vectorStore).similaritySearch(captor.capture());
        return captor.getValue();
    }

    private static Document document(String filePath, int startLine, int endLine, String language,
            double score, String text) {
        return Document.builder()
                .text(text)
                .metadata(Map.of(
                        "filePath", filePath,
                        "startLine", startLine,
                        "endLine", endLine,
                        "language", language))
                .score(score)
                .build();
    }
}
