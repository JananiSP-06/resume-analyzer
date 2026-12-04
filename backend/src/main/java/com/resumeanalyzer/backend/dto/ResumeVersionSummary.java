package com.resumeanalyzer.backend.dto;

import java.time.Instant;

public class ResumeVersionSummary {

    private String id;
    private String versionName;
    private String targetRole;
    private int finalScore;
    private int finalMax;
    private Instant createdAt;

    public ResumeVersionSummary() {
    }

    public ResumeVersionSummary(String id, String versionName, String targetRole,
                                 int finalScore, int finalMax, Instant createdAt) {
        this.id = id;
        this.versionName = versionName;
        this.targetRole = targetRole;
        this.finalScore = finalScore;
        this.finalMax = finalMax;
        this.createdAt = createdAt;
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

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
