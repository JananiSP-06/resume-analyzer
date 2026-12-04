package com.resumeanalyzer.backend.repository;

import com.resumeanalyzer.backend.model.SkillGap;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface SkillGapRepository extends MongoRepository<SkillGap, String> {
    List<SkillGap> findByResumeVersionId(String resumeVersionId);
    Optional<SkillGap> findByIdAndUserId(String id, String userId);
}
