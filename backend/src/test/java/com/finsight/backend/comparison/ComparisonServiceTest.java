package com.finsight.backend.comparison;

import com.finsight.backend.mcp.AgentResult;
import com.finsight.backend.mcp.McpAgentService;
import com.finsight.backend.rag.RagContext;
import com.finsight.backend.rag.RagService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ComparisonServiceTest {

    @Mock
    private RagService ragService;

    @Mock
    private McpAgentService mcpAgentService;

    @InjectMocks
    private ComparisonService comparisonService;

    @Test
    void compareUsesDefaultMetricAndLatestYearWhenValuesAreMissing() {
        when(ragService.retrieveForCompany(anyString(), anyString(), isNull()))
                .thenReturn(new RagContext("Revenue context", List.of()));
        when(mcpAgentService.ask(anyString())).thenReturn(new AgentResult("Comparison result", "openrouter"));

        ComparisonResponse response = comparisonService.compare(
                new ComparisonRequest("Alpha", null, "Beta", null, null)
        );

        assertEquals("Comparison result", response.analysis());
        assertEquals("openrouter", response.provider());
        verify(ragService).retrieveForCompany(
                "revenue, operating income, and profit margins", "Alpha", null
        );
        verify(ragService).retrieveForCompany(
                "revenue, operating income, and profit margins", "Beta", null
        );

        ArgumentCaptor<String> promptCaptor = ArgumentCaptor.forClass(String.class);
        verify(mcpAgentService).ask(promptCaptor.capture());
        assertTrue(promptCaptor.getValue().contains("Entity A: Alpha (Year: Latest)"));
        assertTrue(promptCaptor.getValue().contains("Focus Area: revenue, operating income, and profit margins"));
    }

    @Test
    void compareUsesProvidedMetricAndYears() {
        when(ragService.retrieveForCompany("operating margin", "Alpha", 2024))
                .thenReturn(new RagContext("Alpha evidence", List.of()));
        when(ragService.retrieveForCompany("operating margin", "Beta", 2023))
                .thenReturn(new RagContext("Beta evidence", List.of()));
        when(mcpAgentService.ask(anyString())).thenReturn(new AgentResult("Compared", "gemini"));

        ComparisonResponse response = comparisonService.compare(
                new ComparisonRequest("Alpha", 2024, "Beta", 2023, "operating margin")
        );

        assertEquals("Compared", response.analysis());
        assertEquals("gemini", response.provider());
        ArgumentCaptor<String> promptCaptor = ArgumentCaptor.forClass(String.class);
        verify(mcpAgentService).ask(promptCaptor.capture());
        assertTrue(promptCaptor.getValue().contains("Entity A: Alpha (Year: 2024)"));
        assertTrue(promptCaptor.getValue().contains("Entity B: Beta (Year: 2023)"));
        assertTrue(promptCaptor.getValue().contains("Alpha evidence"));
        assertTrue(promptCaptor.getValue().contains("Beta evidence"));
    }
}
