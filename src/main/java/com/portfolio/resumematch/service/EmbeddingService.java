package com.portfolio.resumematch.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Wraps calls to OpenAI's /embeddings endpoint.
 * Embeddings turn text into a vector of numbers such that texts with similar
 * MEANING end up with vectors that point in similar directions - this is what
 * lets us compare a resume and a JD semantically instead of by exact keyword match.
 */
@Service
public class EmbeddingService {

    private final RestClient restClient;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Value("${openai.embedding-model}")
    private String embeddingModel;

    public EmbeddingService(@Value("${openai.base-url}") String baseUrl,
                             @Value("${openai.api-key}") String apiKey) {
        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey)
                .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .build();
    }

    /**
     * Returns the embedding vector for a piece of text.
     * Throws EmbeddingException on any failure so callers can decide how to handle it
     * (we don't want a flaky third-party API call to silently produce a wrong score).
     */
    public List<Double> embed(String text) {
        // OpenAI embedding inputs are token-limited; truncate defensively.
        String safeText = text.length() > 20000 ? text.substring(0, 20000) : text;

        Map<String, Object> body = Map.of(
                "model", embeddingModel,
                "input", safeText
        );

        try {
            String response = restClient.post()
                    .uri("/embeddings")
                    .body(body)
                    .retrieve()
                    .body(String.class);

            JsonNode root = objectMapper.readTree(response);
            JsonNode vectorNode = root.path("data").get(0).path("embedding");

            List<Double> vector = new ArrayList<>(vectorNode.size());
            for (JsonNode value : vectorNode) {
                vector.add(value.asDouble());
            }
            return vector;
        } catch (Exception e) {
            throw new EmbeddingException("Failed to generate embedding: " + e.getMessage(), e);
        }
    }

    public static class EmbeddingException extends RuntimeException {
        public EmbeddingException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
