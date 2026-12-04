package com.resumeanalyzer.backend.dto;

import java.util.List;

public class FormattingAnalysisResponse {

    private int pageCount;
    private int wordCount;
    private int distinctFontCount;
    private boolean multiColumnDetected;
    private boolean embeddedImagesDetected;
    private List<String> missingSections;
    private List<String> issues;
    private int formattingScore;   // out of 20, per the blueprint's "Formatting: 18/20"
    private int formattingMax;

    public FormattingAnalysisResponse() {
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

    public int getDistinctFontCount() {
        return distinctFontCount;
    }

    public void setDistinctFontCount(int distinctFontCount) {
        this.distinctFontCount = distinctFontCount;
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

    public List<String> getMissingSections() {
        return missingSections;
    }

    public void setMissingSections(List<String> missingSections) {
        this.missingSections = missingSections;
    }

    public List<String> getIssues() {
        return issues;
    }

    public void setIssues(List<String> issues) {
        this.issues = issues;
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
}
