package com.portfolio.resumematch.dto;

import java.util.List;

/**
 * The structured result returned for a single resume-vs-JD analysis.
 * matchScore comes from embedding cosine similarity (deterministic, cheap).
 * The three lists come from the LLM's structured JSON output.
 */
public record AnalysisResponse(
        String sessionId,
        double matchScore,
        List<String> matchedSkills,
        List<String> missingSkills,
        List<String> suggestedBullets
) {}
