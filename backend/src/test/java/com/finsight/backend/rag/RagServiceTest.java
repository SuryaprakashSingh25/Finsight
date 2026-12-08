package com.finsight.backend.rag;

import com.finsight.backend.ai.AIResponse;
import com.finsight.backend.ai.ModelRouter;
import com.finsight.backend.auth.SecurityUtils;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RagServiceTest {

    @Mock
    private VectorStore vectorStore;

    @Mock
    private ModelRouter modelRouter;

    @Mock
    private SecurityUtils securityUtils;

    @InjectMocks
    private RagService ragService;

    @Test
    void answerReturnsFallbackWhenNoDocumentsAreFound() {
        when(securityUtils.getCurrentUserIdString()).thenReturn("user-123");
        when(vectorStore.similaritySearch(any(SearchRequest.class))).thenReturn(List.of());

        RAGResponse response = ragService.answer("What was the revenue?");

        assertEquals("I could not find relevant information in your available documents.", response.answer());
        assertNull(response.provider());
        assertEquals(List.of(), response.sources());
        verify(modelRouter, never()).generateWithFallback(anyString());
    }

    @Test
    void answerIncludesSourceMetadataForRetrievedDocuments() {
        when(securityUtils.getCurrentUserIdString()).thenReturn("user-123");
        Document document = new Document(
                "Revenue was $100 million.",
                Map.of("document", "annual-report.pdf", "page", 4, "chunk_index", 2)
        );
        when(vectorStore.similaritySearch(any(SearchRequest.class))).thenReturn(List.of(document));
        when(modelRouter.generateWithFallback(anyString()))
                .thenReturn(new AIResponse("Revenue was $100 million.", "openrouter"));

        RAGResponse response = ragService.answer("What was the revenue?");

        assertEquals("Revenue was $100 million.", response.answer());
        assertEquals("openrouter", response.provider());
        assertEquals(List.of(new SourceReference("annual-report.pdf", 4, 2)), response.sources());
        verify(modelRouter).generateWithFallback(contains("Revenue was $100 million."));
    }
}
