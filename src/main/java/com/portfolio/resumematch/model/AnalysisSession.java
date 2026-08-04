package com.portfolio.resumematch.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "analysis_sessions")
public class AnalysisSession {

    @Id
    private String id;

    private String userId;

    private String resumeText;
    private String jobDescriptionText;

    // 0-100, derived from embedding cosine similarity
    private double matchScore;

    private List<String> matchedSkills;
    private List<String> missingSkills;
    private List<String> suggestedBullets;

    private long createdAt = System.currentTimeMillis();
}
