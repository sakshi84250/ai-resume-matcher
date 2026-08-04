package com.portfolio.resumematch.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.portfolio.resumematch.dto.LlmGapAnalysis;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * These tests exercise the JSON parsing/validation contract that
 * LlmAnalysisService relies on, without making a real network call.
 * The real service can't easily be unit-tested end-to-end without mocking
 * RestClient - this focuses on the part most likely to break in practice:
 * "the LLM returned something, is it usable?"
 */
class LlmGapAnalysisParsingTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void wellFormedJson_parsesSuccessfully() throws Exception {
        String json = """
                {
                  "matchedSkills": ["Java", "Spring Boot"],
                  "missingSkills": ["Kafka"],
                  "suggestedBullets": ["Highlight your MongoDB aggregation pipeline work"]
                }
                """;

        LlmGapAnalysis result = objectMapper.readValue(json, LlmGapAnalysis.class);

        assertEquals(2, result.matchedSkills().size());
        assertEquals(1, result.missingSkills().size());
        assertTrue(result.matchedSkills().contains("Java"));
    }

    @Test
    void jsonWithExtraUnexpectedFields_isIgnoredNotRejected() throws Exception {
        String json = """
                {
                  "matchedSkills": ["Java"],
                  "missingSkills": [],
                  "suggestedBullets": [],
                  "confidenceLevel": "high"
                }
                """;

        LlmGapAnalysis result = objectMapper.readValue(json, LlmGapAnalysis.class);

        assertEquals(1, result.matchedSkills().size());
    }

    @Test
    void emptyFallback_hasNoNullFields() {
        LlmGapAnalysis empty = LlmGapAnalysis.empty();

        assertNotNull(empty.matchedSkills());
        assertNotNull(empty.missingSkills());
        assertNotNull(empty.suggestedBullets());
        assertTrue(empty.matchedSkills().isEmpty());
    }

    @Test
    void malformedJson_throwsExceptionThatCallerCanCatch() {
        String malformed = "{ this is not valid json";

        assertThrows(Exception.class, () -> objectMapper.readValue(malformed, LlmGapAnalysis.class));
    }
}
