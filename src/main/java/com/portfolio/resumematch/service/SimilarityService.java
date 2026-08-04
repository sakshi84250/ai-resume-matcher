package com.portfolio.resumematch.service;

import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Pure math, deliberately kept dependency-free so it's trivial to unit test
 * without mocking any HTTP calls.
 */
@Service
public class SimilarityService {

    /**
     * Cosine similarity between two vectors, returned in [-1, 1].
     * 1 = identical direction (very similar meaning), 0 = unrelated, -1 = opposite.
     */
    public double cosineSimilarity(List<Double> a, List<Double> b) {
        if (a.size() != b.size()) {
            throw new IllegalArgumentException("Vectors must be the same length to compare");
        }
        if (a.isEmpty()) {
            throw new IllegalArgumentException("Vectors must not be empty");
        }

        double dotProduct = 0.0;
        double normA = 0.0;
        double normB = 0.0;

        for (int i = 0; i < a.size(); i++) {
            dotProduct += a.get(i) * b.get(i);
            normA += a.get(i) * a.get(i);
            normB += b.get(i) * b.get(i);
        }

        if (normA == 0.0 || normB == 0.0) {
            return 0.0;
        }

        return dotProduct / (Math.sqrt(normA) * Math.sqrt(normB));
    }

    /**
     * Converts a raw cosine similarity (-1 to 1) into a friendlier 0-100 match score.
     * In practice, resume/JD embedding similarity rarely goes negative or near 1,
     * so we rescale the realistic band (~0.1 to ~0.9) to spread scores meaningfully
     * across 0-100 instead of everything clustering at 70-85.
     */
    public double toMatchScore(double cosineSimilarity) {
        double clamped = Math.max(0.0, Math.min(1.0, cosineSimilarity));
        double rescaled = (clamped - 0.1) / (0.9 - 0.1);
        double score = rescaled * 100;
        return Math.max(0.0, Math.min(100.0, Math.round(score * 10.0) / 10.0));
    }
}
