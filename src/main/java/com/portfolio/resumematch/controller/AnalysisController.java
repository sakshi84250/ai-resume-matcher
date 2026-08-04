package com.portfolio.resumematch.controller;

import com.portfolio.resumematch.dto.AnalysisResponse;
import com.portfolio.resumematch.model.AnalysisSession;
import com.portfolio.resumematch.repository.AnalysisSessionRepository;
import com.portfolio.resumematch.service.AnalysisOrchestrationService;
import com.portfolio.resumematch.service.PdfExtractionService;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api")
public class AnalysisController {

    private final AnalysisOrchestrationService orchestrationService;
    private final PdfExtractionService pdfExtractionService;
    private final AnalysisSessionRepository analysisSessionRepository;

    public AnalysisController(AnalysisOrchestrationService orchestrationService,
                               PdfExtractionService pdfExtractionService,
                               AnalysisSessionRepository analysisSessionRepository) {
        this.orchestrationService = orchestrationService;
        this.pdfExtractionService = pdfExtractionService;
        this.analysisSessionRepository = analysisSessionRepository;
    }

    /**
     * Public demo endpoint (rate-limited by IP, see RateLimitFilter).
     * Accepts either a PDF resume upload or raw resume text, plus a JD as text.
     * If the caller is authenticated (JWT present), the session is tied to their
     * account so it shows up in their history; otherwise it's saved anonymously.
     */
    @PostMapping(value = "/analyze", consumes = "multipart/form-data")
    public AnalysisResponse analyze(
            @RequestParam(value = "resumeFile", required = false) MultipartFile resumeFile,
            @RequestParam(value = "resumeText", required = false) String resumeTextParam,
            @RequestParam("jobDescriptionText") @NotBlank String jobDescriptionText) {

        String resumeText = resolveResumeText(resumeFile, resumeTextParam);
        String userId = currentUserIdOrNull();

        return orchestrationService.runAnalysis(userId, resumeText, jobDescriptionText);
    }

    /**
     * JWT-protected: returns the authenticated user's past analyses.
     */
    @GetMapping("/analyses")
    public List<AnalysisSession> myAnalyses() {
        String userId = currentUserIdOrNull();
        if (userId == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Login required to view history");
        }
        return analysisSessionRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }

    private String resolveResumeText(MultipartFile resumeFile, String resumeTextParam) {
        if (resumeFile != null && !resumeFile.isEmpty()) {
            return pdfExtractionService.extractText(resumeFile);
        }
        if (resumeTextParam != null && !resumeTextParam.isBlank()) {
            return resumeTextParam;
        }
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "Provide either resumeFile (PDF) or resumeText");
    }

    private String currentUserIdOrNull() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getPrincipal())) {
            return null;
        }
        return (String) auth.getPrincipal();
    }
}
