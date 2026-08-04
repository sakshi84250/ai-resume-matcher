package com.portfolio.resumematch.repository;

import com.portfolio.resumematch.model.AnalysisSession;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface AnalysisSessionRepository extends MongoRepository<AnalysisSession, String> {
    List<AnalysisSession> findByUserIdOrderByCreatedAtDesc(String userId);
}
