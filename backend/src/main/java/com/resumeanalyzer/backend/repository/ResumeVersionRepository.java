package com.resumeanalyzer.backend.repository;

import com.resumeanalyzer.backend.model.ResumeVersion;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface ResumeVersionRepository extends MongoRepository<ResumeVersion, String> {
    List<ResumeVersion> findByUserIdOrderByCreatedAtDesc(String userId);
    Optional<ResumeVersion> findByIdAndUserId(String id, String userId);
}
