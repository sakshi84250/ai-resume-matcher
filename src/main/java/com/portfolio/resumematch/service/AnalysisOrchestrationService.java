package com.portfolio.resumematch.service;

import com.portfolio.resumematch.dto.AnalysisResponse;
import com.portfolio.resumematch.dto.LlmGapAnalysis;
import com.portfolio.resumematch.model.AnalysisSession;
import com.portfolio.resumematch.repository.AnalysisSessionRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class AnalysisOrchestrationService {

    private final EmbeddingService embeddingService;
    private final SimilarityService similarityService;
    private final LlmAnalysisService llmAnalysisService;
    private final AnalysisSessionRepository analysisSessionRepository;

    public AnalysisOrchestrationService(EmbeddingService embeddingService,
                                         SimilarityService similarityService,
                                         LlmAnalysisService llmAnalysisService,
                                         AnalysisSessionRepository analysisSessionRepository) {
        this.embeddingService = embeddingService;
        this.similarityService = similarityService;
        this.llmAnalysisService = llmAnalysisService;
        this.analysisSessionRepository = analysisSessionRepository;
    }

    public AnalysisResponse runAnalysis(String userId, String resumeText, String jobDescriptionText) {
        // 1. Embed both texts and compute a deterministic, cheap similarity score.
        List<Double> resumeVector = embeddingService.embed(resumeText);
        List<Double> jdVector = embeddingService.embed(jobDescriptionText);
        double cosine = similarityService.cosineSimilarity(resumeVector, jdVector);
        double matchScore = similarityService.toMatchScore(cosine);

        // 2. Ask the LLM for structured, human-readable gap analysis.
        LlmGapAnalysis gapAnalysis = llmAnalysisService.analyze(resumeText, jobDescriptionText);

        // 3. Persist the session so the user can look back at past analyses.
        AnalysisSession session = new AnalysisSession();
        session.setUserId(userId);
        session.setResumeText(resumeText);
        session.setJobDescriptionText(jobDescriptionText);
        session.setMatchScore(matchScore);
        session.setMatchedSkills(gapAnalysis.matchedSkills());
        session.setMissingSkills(gapAnalysis.missingSkills());
        session.setSuggestedBullets(gapAnalysis.suggestedBullets());

        AnalysisSession saved = analysisSessionRepository.save(session);

        return new AnalysisResponse(
                saved.getId(),
                matchScore,
                gapAnalysis.matchedSkills(),
                gapAnalysis.missingSkills(),
                gapAnalysis.suggestedBullets()
        );
    }
}
