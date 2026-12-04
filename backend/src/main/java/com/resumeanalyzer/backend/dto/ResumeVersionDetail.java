package com.resumeanalyzer.backend.dto;

import java.time.Instant;
import java.util.List;

public class ResumeVersionDetail {

    private String id;
    private String versionName;
    private String targetRole;
    private String originalFilename;

    private int formattingScore;
    private int formattingMax;
    private List<String> formattingIssues;
    private List<String> missingSections;
    private boolean multiColumnDetected;
    private boolean embeddedImagesDetected;
    private int pageCount;
    private int wordCount;

    private int keywordMatchPercent;
    private int keywordMatchScore;
    private int keywordMatchMax;
    private int contentQualityScore;
    private int contentQualityMax;
    private List<String> matchedKeywords;
    private List<String> missingSkills;
    private List<WeakBulletPoint> weakBullets;
    private String overallImpression;

    private int finalScore;
    private int finalMax;

    private List<SkillGapResponse> skillGaps;
    private Instant createdAt;

    public ResumeVersionDetail() {
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getVersionName() {
        return versionName;
    }

    public void setVersionName(String versionName) {
        this.versionName = versionName;
    }

    public String getTargetRole() {
        return targetRole;
    }

    public void setTargetRole(String targetRole) {
        this.targetRole = targetRole;
    }

    public String getOriginalFilename() {
        return originalFilename;
    }

    public void setOriginalFilename(String originalFilename) {
        this.originalFilename = originalFilename;
    }

    public int getFormattingScore() {
        return formattingScore;
    }

    public void setFormattingScore(int formattingScore) {
        this.formattingScore = formattingScore;
    }

    public int getFormattingMax() {
        return formattingMax;
    }

    public void setFormattingMax(int formattingMax) {
        this.formattingMax = formattingMax;
    }

    public List<String> getFormattingIssues() {
        return formattingIssues;
    }

    public void setFormattingIssues(List<String> formattingIssues) {
        this.formattingIssues = formattingIssues;
    }

    public List<String> getMissingSections() {
        return missingSections;
    }

    public void setMissingSections(List<String> missingSections) {
        this.missingSections = missingSections;
    }

    public boolean isMultiColumnDetected() {
        return multiColumnDetected;
    }

    public void setMultiColumnDetected(boolean multiColumnDetected) {
        this.multiColumnDetected = multiColumnDetected;
    }

    public boolean isEmbeddedImagesDetected() {
        return embeddedImagesDetected;
    }

    public void setEmbeddedImagesDetected(boolean embeddedImagesDetected) {
        this.embeddedImagesDetected = embeddedImagesDetected;
    }

    public int getPageCount() {
        return pageCount;
    }

    public void setPageCount(int pageCount) {
        this.pageCount = pageCount;
    }

    public int getWordCount() {
        return wordCount;
    }

    public void setWordCount(int wordCount) {
        this.wordCount = wordCount;
    }

    public int getKeywordMatchPercent() {
        return keywordMatchPercent;
    }

    public void setKeywordMatchPercent(int keywordMatchPercent) {
        this.keywordMatchPercent = keywordMatchPercent;
    }

    public int getKeywordMatchScore() {
        return keywordMatchScore;
    }

    public void setKeywordMatchScore(int keywordMatchScore) {
        this.keywordMatchScore = keywordMatchScore;
    }

    public int getKeywordMatchMax() {
        return keywordMatchMax;
    }

    public void setKeywordMatchMax(int keywordMatchMax) {
        this.keywordMatchMax = keywordMatchMax;
    }

    public int getContentQualityScore() {
        return contentQualityScore;
    }

    public void setContentQualityScore(int contentQualityScore) {
        this.contentQualityScore = contentQualityScore;
    }

    public int getContentQualityMax() {
        return contentQualityMax;
    }

    public void setContentQualityMax(int contentQualityMax) {
        this.contentQualityMax = contentQualityMax;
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

    public int getFinalScore() {
        return finalScore;
    }

    public void setFinalScore(int finalScore) {
        this.finalScore = finalScore;
    }

    public int getFinalMax() {
        return finalMax;
    }

    public void setFinalMax(int finalMax) {
        this.finalMax = finalMax;
    }

    public List<SkillGapResponse> getSkillGaps() {
        return skillGaps;
    }

    public void setSkillGaps(List<SkillGapResponse> skillGaps) {
        this.skillGaps = skillGaps;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
