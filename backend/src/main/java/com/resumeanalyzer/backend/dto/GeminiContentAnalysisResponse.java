package com.resumeanalyzer.backend.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

public class GeminiContentAnalysisResponse {

    private int keywordMatchPercent;
    private int contentQualityScore; // 0-20, Gemini's judgment of bullet clarity/impact/relevance
    private List<String> matchedKeywords;
    private List<String> missingSkills;
    private List<WeakBulletPoint> weakBullets;
    private String overallImpression;

    // True when every Gemini model was unavailable and this is only a rough, locally computed
    // keyword estimate (no AI scoring, no bullet rewrites, no recommendations).
    private boolean aiUnavailable;

    // Filled by the same Gemini call (so analysis + recommendations cost 1 request, not 5).
    // WRITE_ONLY: read from Gemini's JSON, but not echoed to the browser - the API already
    // returns these separately as `recommendations`.
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private List<SkillRecommendation> skillRecommendations;

    public GeminiContentAnalysisResponse() {
    }

    public int getKeywordMatchPercent() {
        return keywordMatchPercent;
    }

    public void setKeywordMatchPercent(int keywordMatchPercent) {
        this.keywordMatchPercent = keywordMatchPercent;
    }

    public int getContentQualityScore() {
        return contentQualityScore;
    }

    public void setContentQualityScore(int contentQualityScore) {
        this.contentQualityScore = contentQualityScore;
    }

    public List<String> getMatchedKeywords() {
        return matchedKeywords;
    }

    public void setMatchedKeywords(List<String> matchedKeywords) {
        this.matchedKeywords = matchedKeywords;
    }

    public List<String> getMissingSkills() {
        return missingSkills;
    }

    public void setMissingSkills(List<String> missingSkills) {
        this.missingSkills = missingSkills;
    }

    public List<WeakBulletPoint> getWeakBullets() {
        return weakBullets;
    }

    public void setWeakBullets(List<WeakBulletPoint> weakBullets) {
        this.weakBullets = weakBullets;
    }

    public String getOverallImpression() {
        return overallImpression;
    }

    public void setOverallImpression(String overallImpression) {
        this.overallImpression = overallImpression;
    }

    public List<SkillRecommendation> getSkillRecommendations() {
        return skillRecommendations;
    }

    public void setSkillRecommendations(List<SkillRecommendation> skillRecommendations) {
        this.skillRecommendations = skillRecommendations;
    }

    public boolean isAiUnavailable() {
        return aiUnavailable;
    }

    public void setAiUnavailable(boolean aiUnavailable) {
        this.aiUnavailable = aiUnavailable;
    }
}
