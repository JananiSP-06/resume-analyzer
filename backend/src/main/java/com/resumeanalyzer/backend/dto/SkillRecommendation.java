package com.resumeanalyzer.backend.dto;

public class SkillRecommendation {

    private String skill;
    private String youtubeSearchQuery;
    private String courseSuggestion;
    private String miniProjectIdea;
    private String estimatedLearningTime;

    public SkillRecommendation() {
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

    // Client-side (React) builds the real clickable YouTube/course search
    // URLs from youtubeSearchQuery — never trust an LLM-generated URL directly,
    // per the blueprint's "avoids hallucinated broken links" design.
}
