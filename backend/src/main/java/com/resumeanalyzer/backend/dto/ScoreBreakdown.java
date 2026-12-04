package com.resumeanalyzer.backend.dto;

public class ScoreBreakdown {

    private int formattingScore;
    private int formattingMax;
    private int keywordMatchScore;
    private int keywordMatchMax;
    private int contentQualityScore;
    private int contentQualityMax;
    private int finalScore;
    private int finalMax;

    public ScoreBreakdown() {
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
}
