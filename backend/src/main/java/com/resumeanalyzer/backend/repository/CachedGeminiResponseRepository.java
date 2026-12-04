package com.resumeanalyzer.backend.repository;

import com.resumeanalyzer.backend.model.CachedGeminiResponse;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface CachedGeminiResponseRepository extends MongoRepository<CachedGeminiResponse, String> {
}
