package com.portfolio.resumematch.service;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SimilarityServiceTest {

    private final SimilarityService similarityService = new SimilarityService();

    @Test
    void identicalVectors_haveSimilarityOfOne() {
        List<Double> vector = List.of(1.0, 2.0, 3.0);
        double similarity = similarityService.cosineSimilarity(vector, vector);
        assertEquals(1.0, similarity, 0.0001);
    }

    @Test
    void orthogonalVectors_haveSimilarityOfZero() {
        List<Double> a = List.of(1.0, 0.0);
        List<Double> b = List.of(0.0, 1.0);
        double similarity = similarityService.cosineSimilarity(a, b);
        assertEquals(0.0, similarity, 0.0001);
    }

    @Test
    void oppositeVectors_haveSimilarityOfNegativeOne() {
        List<Double> a = List.of(1.0, 1.0);
        List<Double> b = List.of(-1.0, -1.0);
        double similarity = similarityService.cosineSimilarity(a, b);
        assertEquals(-1.0, similarity, 0.0001);
    }

    @Test
    void mismatchedVectorLengths_throwsException() {
        List<Double> a = List.of(1.0, 2.0);
        List<Double> b = List.of(1.0, 2.0, 3.0);
        assertThrows(IllegalArgumentException.class, () -> similarityService.cosineSimilarity(a, b));
    }

    @Test
    void emptyVectors_throwException() {
        assertThrows(IllegalArgumentException.class,
                () -> similarityService.cosineSimilarity(List.of(), List.of()));
    }

    @Test
    void zeroVector_returnsZeroSimilarityInsteadOfDividingByZero() {
        List<Double> zero = List.of(0.0, 0.0);
        List<Double> other = List.of(1.0, 1.0);
        double similarity = similarityService.cosineSimilarity(zero, other);
        assertEquals(0.0, similarity, 0.0001);
    }

    @Test
    void toMatchScore_clampsToZeroToHundredRange() {
        assertEquals(0.0, similarityService.toMatchScore(-1.0));
        assertEquals(100.0, similarityService.toMatchScore(1.0));
    }

    @Test
    void toMatchScore_higherSimilarityYieldsHigherScore() {
        double lowScore = similarityService.toMatchScore(0.2);
        double highScore = similarityService.toMatchScore(0.8);
        assertTrue(highScore > lowScore, "Higher cosine similarity should produce a higher match score");
    }
}
