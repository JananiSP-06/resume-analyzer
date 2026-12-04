package com.resumeanalyzer.backend.dto;

public class WeakBulletPoint {

    private String original;
    private String suggestion;
    private String reason;

    public WeakBulletPoint() {
    }

    public String getOriginal() {
        return original;
    }

    public void setOriginal(String original) {
        this.original = original;
    }

    public String getSuggestion() {
        return suggestion;
    }

    public void setSuggestion(String suggestion) {
        this.suggestion = suggestion;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }
}
