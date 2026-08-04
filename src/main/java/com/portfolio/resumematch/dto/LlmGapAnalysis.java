package com.portfolio.resumematch.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

/**
 * Mirrors the JSON schema we force the LLM to respond with.
 * @JsonIgnoreProperties guards against the model adding extra fields we didn't ask for.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record LlmGapAnalysis(
        List<String> matchedSkills,
        List<String> missingSkills,
        List<String> suggestedBullets
) {
    /**
     * A safe fallback used when the LLM response fails to parse or validate.
     * We'd rather degrade gracefully than throw a 500 at the user.
     */
    public static LlmGapAnalysis empty() {
        return new LlmGapAnalysis(List.of(), List.of(), List.of());
    }
}
