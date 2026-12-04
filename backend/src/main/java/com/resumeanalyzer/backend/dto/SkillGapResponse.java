package com.resumeanalyzer.backend.dto;

public class SkillGapResponse {

    private String id;
    private String skill;
    private String youtubeSearchQuery;
    private String courseSuggestion;
    private String miniProjectIdea;
    private String estimatedLearningTime;
    private boolean resolved;

    public SkillGapResponse() {
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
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
}
