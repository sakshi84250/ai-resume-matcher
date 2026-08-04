package com.portfolio.resumematch.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.portfolio.resumematch.dto.LlmGapAnalysis;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

/**
 * Calls the LLM to produce a structured gap analysis between a resume and a JD.
 *
 * The hard part isn't calling the API - it's making sure what comes back is
 * something your code can actually rely on. We do that by:
 *   1. Using OpenAI's "json_schema" response format so the model is constrained
 *      to return exactly the shape we define (no free-text wrapper, no markdown fences).
 *   2. Validating the parsed result before trusting it - if fields are missing/wrong-typed,
 *      we fall back to LlmGapAnalysis.empty() rather than surface a broken response to the user.
 */
@Service
public class LlmAnalysisService {

    private static final Logger log = LoggerFactory.getLogger(LlmAnalysisService.class);

    private final RestClient restClient;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Value("${openai.chat-model}")
    private String chatModel;

    public LlmAnalysisService(@Value("${openai.base-url}") String baseUrl,
                               @Value("${openai.api-key}") String apiKey) {
        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey)
                .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .build();
    }

    public LlmGapAnalysis analyze(String resumeText, String jobDescriptionText) {
        Map<String, Object> jsonSchema = buildJsonSchema();

        String systemPrompt = """
                You are a technical recruiter assistant. Compare the candidate's resume
                against the job description. Identify skills/keywords present in both
                (matchedSkills), important skills/keywords the JD asks for that the resume
                does NOT clearly show (missingSkills), and 2-3 concrete, honest bullet point
                suggestions the candidate could add or rewrite to better align with the JD
                (suggestedBullets). Do not invent experience the candidate doesn't have -
                suggestedBullets should rephrase or emphasize things plausibly already true,
                not fabricate new claims. Respond only in the required JSON structure.
                """;

        String userPrompt = """
                RESUME:
                %s

                JOB DESCRIPTION:
                %s
                """.formatted(truncate(resumeText, 12000), truncate(jobDescriptionText, 6000));

        Map<String, Object> body = Map.of(
                "model", chatModel,
                "messages", List.of(
                        Map.of("role", "system", "content", systemPrompt),
                        Map.of("role", "user", "content", userPrompt)
                ),
                "response_format", Map.of(
                        "type", "json_schema",
                        "json_schema", jsonSchema
                ),
                "temperature", 0.2
        );

        try {
            String response = restClient.post()
                    .uri("/chat/completions")
                    .body(body)
                    .retrieve()
                    .body(String.class);

            String content = objectMapper.readTree(response)
                    .path("choices").get(0)
                    .path("message").path("content")
                    .asText();

            return parseAndValidate(content);
        } catch (Exception e) {
            log.error("LLM analysis call failed, degrading to empty result", e);
            return LlmGapAnalysis.empty();
        }
    }

    private LlmGapAnalysis parseAndValidate(String rawJson) {
        try {
            LlmGapAnalysis parsed = objectMapper.readValue(rawJson, LlmGapAnalysis.class);

            if (parsed.matchedSkills() == null || parsed.missingSkills() == null
                    || parsed.suggestedBullets() == null) {
                log.warn("LLM response missing expected fields, degrading to empty result");
                return LlmGapAnalysis.empty();
            }
            return parsed;
        } catch (Exception e) {
            log.warn("Failed to parse LLM JSON response: {}", rawJson, e);
            return LlmGapAnalysis.empty();
        }
    }

    private String truncate(String text, int maxChars) {
        return text.length() > maxChars ? text.substring(0, maxChars) : text;
    }

    /**
     * Defines the exact JSON shape the model is constrained to return.
     * This is what makes the output reliable enough to parse with confidence,
     * instead of hoping the model's free-text happens to be valid JSON.
     */
    private Map<String, Object> buildJsonSchema() {
        Map<String, Object> stringArray = Map.of(
                "type", "array",
                "items", Map.of("type", "string")
        );

        Map<String, Object> properties = Map.of(
                "matchedSkills", stringArray,
                "missingSkills", stringArray,
                "suggestedBullets", stringArray
        );

        Map<String, Object> schema = Map.of(
                "type", "object",
                "properties", properties,
                "required", List.of("matchedSkills", "missingSkills", "suggestedBullets"),
                "additionalProperties", false
        );

        return Map.of(
                "name", "gap_analysis",
                "strict", true,
                "schema", schema
        );
    }
}
