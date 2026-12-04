package com.resumeanalyzer.backend.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document(collection = "skill_gaps")
public class SkillGap {

    @Id
    private String id;

    @Indexed
    private String userId;

    @Indexed
    private String resumeVersionId;

    private String skill;
    private String youtubeSearchQuery;
    private String courseSuggestion;
    private String miniProjectIdea;
    private String estimatedLearningTime;

    private boolean resolved = false;
    private Instant createdAt;

    public SkillGap() {
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getResumeVersionId() {
        return resumeVersionId;
    }

    public void setResumeVersionId(String resumeVersionId) {
        this.resumeVersionId = resumeVersionId;
    }

    public String getSkill() {
        return skill;
    }

    public void setSkill(String skill) {
        this.skill = skill;
    }

    public String getYoutubeSearchQuery() {
        return youtubeSearchQuery;
    }

    public void setYoutubeSearchQuery(String youtubeSearchQuery) {
        this.youtubeSearchQuery = youtubeSearchQuery;
    }

    public String getCourseSuggestion() {
        return courseSuggestion;
    }

    public void setCourseSuggestion(String courseSuggestion) {
        this.courseSuggestion = courseSuggestion;
    }

    public String getMiniProjectIdea() {
        return miniProjectIdea;
    }

    public void setMiniProjectIdea(String miniProjectIdea) {
        this.miniProjectIdea = miniProjectIdea;
    }

    public String getEstimatedLearningTime() {
        return estimatedLearningTime;
    }

    public void setEstimatedLearningTime(String estimatedLearningTime) {
        this.estimatedLearningTime = estimatedLearningTime;
    }

    public boolean isResolved() {
        return resolved;
    }

    public void setResolved(boolean resolved) {
        this.resolved = resolved;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
